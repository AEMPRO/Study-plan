package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.PlannerSettings
import com.example.notifications.NotificationHelper
import com.example.ui.theme.PlannerTheme
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    settings: PlannerSettings,
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onRebuildSchedule: (startDate: String, examDate: String, normalStart: String, normalEnd: String) -> Unit,
    onResetAll: () -> Unit,
    onUpdateNotificationSettings: (
        enabled: Boolean,
        leadMins: Int,
        alsoAtStart: Boolean,
        morningEnabled: Boolean,
        morningHour: Int,
        morningMinute: Int
    ) -> Unit,
    onSendTestNotification: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = PlannerTheme.palette
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var startDate by remember(settings.startDate) { mutableStateOf(settings.startDate) }
    var examDate by remember(settings.examDate) { mutableStateOf(settings.examDate) }
    var normalStart by remember(settings.normalStart) { mutableStateOf(settings.normalStart) }
    var normalEnd by remember(settings.normalEnd) { mutableStateOf(settings.normalEnd) }

    var notifEnabled by remember(settings.notificationsEnabled) { mutableStateOf(settings.notificationsEnabled) }
    var leadMins by remember(settings.leadTimeMinutes) { mutableIntStateOf(settings.leadTimeMinutes) }
    var alsoAtStart by remember(settings.alsoAlertAtStart) { mutableStateOf(settings.alsoAlertAtStart) }
    var morningEnabled by remember(settings.morningSummaryEnabled) { mutableStateOf(settings.morningSummaryEnabled) }
    var morningHour by remember(settings.morningSummaryHour) { mutableIntStateOf(settings.morningSummaryHour) }
    var morningMinute by remember(settings.morningSummaryMinute) { mutableIntStateOf(settings.morningSummaryMinute) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.bg,
        contentColor = p.text,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(p.borderStrong)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "إعدادات الجدول والإشعارات",
                style = MaterialTheme.typography.titleLarge,
                color = p.text
            )

            // Section 1: Schedule Dates & Hours
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(p.cardRadius),
                color = p.surface,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = p.modeColor, modifier = Modifier.size(18.dp))
                        Text(
                            text = "التواريخ وساعات اليوم العادي",
                            style = MaterialTheme.typography.titleSmall,
                            color = p.modeColor
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PickerField(
                            label = "تاريخ البدء",
                            value = startDate,
                            onClick = {
                                val cal = DateUtils.parseDate(startDate)
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        startDate = "$y-${DateUtils.pad2(m + 1)}-${DateUtils.pad2(d)}"
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PickerField(
                            label = "تاريخ الامتحان",
                            value = examDate,
                            onClick = {
                                val cal = DateUtils.parseDate(examDate)
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        examDate = "$y-${DateUtils.pad2(m + 1)}-${DateUtils.pad2(d)}"
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PickerField(
                            label = "بداية اليوم العادي",
                            value = normalStart,
                            onClick = {
                                val mins = DateUtils.parseHHMM(normalStart, 11 * 60)
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> normalStart = DateUtils.fmtHHMM24(h, m) },
                                    mins / 60,
                                    mins % 60,
                                    true
                                ).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PickerField(
                            label = "نهاية اليوم العادي",
                            value = normalEnd,
                            onClick = {
                                val mins = DateUtils.parseHHMM(normalEnd, 21 * 60)
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> normalEnd = DateUtils.fmtHHMM24(h, m) },
                                    mins / 60,
                                    mins % 60,
                                    true
                                ).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onRebuildSchedule(startDate, examDate, normalStart, normalEnd)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.modeColor,
                                contentColor = p.watchText
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rebuild_schedule_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تحديث الجدول", fontWeight = FontWeight.ExtraBold)
                        }

                        OutlinedButton(
                            onClick = {
                                onResetAll()
                                onDismiss()
                            },
                            border = BorderStroke(1.dp, p.borderStrong),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("reset_all_button")
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إعادة ضبط", color = p.textSecondary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Section 2: Smart Notifications
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(p.cardRadius),
                color = p.surface,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = p.modeColor, modifier = Modifier.size(18.dp))
                        Text(
                            text = "الإشعارات الذكية للمهام",
                            style = MaterialTheme.typography.titleSmall,
                            color = p.modeColor
                        )
                    }

                    if (!hasNotificationPermission) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x26F59E0B),
                            border = BorderStroke(1.dp, Color(0x66F59E0B))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "إذن الإشعارات غير مفعّل بعد.",
                                    color = p.text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    colors = ButtonDefaults.buttonColors(containerColor = p.modeColor, contentColor = p.watchText),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("تفعيل", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    SettingSwitchRow(
                        title = "تنبيهات المحاضرات والمراجعة",
                        subtitle = "مع أزرار: فتح الفيديو، تأجيل 10 د، تم (بدون الاستراحات)",
                        checked = notifEnabled,
                        onCheckedChange = {
                            notifEnabled = it
                            onUpdateNotificationSettings(it, leadMins, alsoAtStart, morningEnabled, morningHour, morningMinute)
                        }
                    )

                    if (notifEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "وقت التذكير:",
                                color = p.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(10 to "قبل 10 د", 0 to "عند البداية", 15 to "قبل 15 د").forEach { (mins, label) ->
                                    val active = leadMins == mins
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) p.modeBg else Color.White.copy(alpha = 0.04f))
                                            .border(1.dp, if (active) p.borderStrong else p.border, RoundedCornerShape(10.dp))
                                            .clickable {
                                                leadMins = mins
                                                onUpdateNotificationSettings(notifEnabled, mins, alsoAtStart, morningEnabled, morningHour, morningMinute)
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (active) p.modeColor else p.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }

                        if (leadMins > 0) {
                            SettingSwitchRow(
                                title = "تنبيه إضافي لحظة البداية",
                                subtitle = "إرسال إشعار ثانٍ عند بداية المهمة بالضبط",
                                checked = alsoAtStart,
                                onCheckedChange = {
                                    alsoAtStart = it
                                    onUpdateNotificationSettings(notifEnabled, leadMins, it, morningEnabled, morningHour, morningMinute)
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = p.border)

                    SettingSwitchRow(
                        title = "الملخص الصباحي اليومي",
                        subtitle = "يعرض عدد مهام اليوم وإجمالي الساعات كل صباح",
                        checked = morningEnabled,
                        onCheckedChange = {
                            morningEnabled = it
                            onUpdateNotificationSettings(notifEnabled, leadMins, alsoAtStart, it, morningHour, morningMinute)
                        }
                    )

                    if (morningEnabled) {
                        PickerField(
                            label = "وقت الملخص الصباحي",
                            value = DateUtils.fmtMin(morningHour * 60 + morningMinute),
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        morningHour = h
                                        morningMinute = m
                                        onUpdateNotificationSettings(notifEnabled, leadMins, alsoAtStart, morningEnabled, h, m)
                                    },
                                    morningHour,
                                    morningMinute,
                                    false
                                ).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (!canScheduleExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                                } catch (_: Exception) {}
                            },
                            border = BorderStroke(1.dp, p.borderStrong),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = p.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تفعيل المنبه الدقيق (اختياري)", color = p.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (!hasNotificationPermission) {
                                onRequestNotificationPermission()
                            } else {
                                onSendTestNotification()
                                NotificationHelper.showTestNotification(context)
                            }
                        },
                        border = BorderStroke(1.dp, p.modeColor.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_notification_button")
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = p.modeColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إرسال إشعار تجريبي الآن", color = p.modeColor, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun PickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = p.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.35f))
                .border(1.dp, p.border, RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Text(
                text = value,
                color = p.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val p = PlannerTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = p.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = subtitle,
                color = p.textSecondary,
                fontSize = 11.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.watchText,
                checkedTrackColor = p.modeColor,
                uncheckedThumbColor = p.textSecondary,
                uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
            )
        )
    }
}
