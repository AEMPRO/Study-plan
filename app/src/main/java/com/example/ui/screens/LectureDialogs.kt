package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.InfoDialogContent
import com.example.data.Lecture
import com.example.data.Subject
import com.example.ui.components.StudioPillChip
import com.example.ui.theme.PlannerTheme

@Composable
fun AddEditLectureDialog(
    editing: Lecture?,
    onDismiss: () -> Unit,
    onSave: (subject: Subject, title: String, hours: Double, minHours: Double, pagesRef: String, link: String, pomodoroMins: Int) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val p = PlannerTheme.palette
    var subject by remember(editing) { mutableStateOf(editing?.subject ?: Subject.ANATOMY) }
    var title by remember(editing) { mutableStateOf(editing?.title.orEmpty()) }
    var hoursText by remember(editing) { mutableStateOf((editing?.normalHours ?: 4.0).toString()) }
    var minHoursText by remember(editing) { mutableStateOf((editing?.minHours ?: 2.5).toString()) }
    var pagesRef by remember(editing) { mutableStateOf(editing?.pagesRef.orEmpty()) }
    var link by remember(editing) { mutableStateOf(editing?.link.orEmpty()) }
    var pomoMinsText by remember(editing) {
        mutableStateOf(if ((editing?.pomodoroMins ?: 0) > 0) editing!!.pomodoroMins.toString() else "")
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = p.primary,
        unfocusedBorderColor = p.border,
        focusedTextColor = p.onSurface,
        unfocusedTextColor = p.onSurface,
        focusedLabelColor = p.primary,
        unfocusedLabelColor = p.onSurfaceMuted,
        cursorColor = p.primary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        titleContentColor = p.onSurface,
        title = {
            Text(
                text = if (editing == null) "إضافة محاضرة جديدة" else "تعديل المحاضرة",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "المادة",
                    style = MaterialTheme.typography.labelMedium.copy(color = p.onSurfaceMuted)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Subject.questionSubjects.filter { it != Subject.OTHER }.forEach { s ->
                        StudioPillChip(
                            label = s.label,
                            selected = subject == s,
                            onClick = { subject = s },
                            accentColor = p.subjectColor(s)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان المحاضرة") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("lecture_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { hoursText = it },
                        label = { Text("ساعات (عادي)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minHoursText,
                        onValueChange = { minHoursText = it },
                        label = { Text("أقل ساعات") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = pagesRef,
                    onValueChange = { pagesRef = it },
                    label = { Text("الصفحات (مثال: Ana ص 10–25)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text("رابط فيديو YouTube") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                val previewHours = hoursText.toDoubleOrNull() ?: 4.0
                val autoPomo = when {
                    previewHours <= 3.0 -> 25
                    previewHours <= 4.0 -> 30
                    previewHours <= 4.5 -> 40
                    previewHours <= 5.0 -> 45
                    previewHours <= 5.5 -> 50
                    else -> 60
                }
                OutlinedTextField(
                    value = pomoMinsText,
                    onValueChange = { pomoMinsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("وقت البومودورو بالدقائق (تلقائي: $autoPomo د)") },
                    placeholder = { Text("اتركه فارغاً للتلقائي ($autoPomo دقيقة)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = hoursText.toDoubleOrNull() ?: 4.0
                    val minH = minHoursText.toDoubleOrNull() ?: (h * 0.7)
                    val pomoM = pomoMinsText.toIntOrNull()?.takeIf { it in 5..180 } ?: 0
                    if (title.isNotBlank()) {
                        onSave(subject, title, h, minH, pagesRef, link, pomoM)
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                shape = RoundedCornerShape(p.buttonRadius),
                modifier = Modifier.testTag("save_lecture_button")
            ) {
                Text(if (editing == null) "إضافة" else "حفظ")
            }
        },
        dismissButton = {
            Row {
                if (editing != null && onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("حذف", color = p.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("إلغاء", color = p.onSurfaceMuted)
                }
            }
        }
    )
}

@Composable
fun SmartRescheduleDialog(
    overdueLectures: List<Lecture>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val p = PlannerTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        title = {
            Text(
                text = "إعادة توزيع المتأخرات بذكاء",
                style = MaterialTheme.typography.titleLarge.copy(color = p.onSurface)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "لديك ${overdueLectures.size} محاضرة غير مكتملة من أيام سابقة. سيتم الاحتفاظ بسجل الأيام الماضية المكتمل وإعادة توزيع المتبقي بدءاً من اليوم حتى يوم المراجعة.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = p.onSurfaceMuted)
                )
                Spacer(modifier = Modifier.height(4.dp))
                overdueLectures.take(5).forEach { lec ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = p.surfaceAlt,
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = lec.title,
                                style = MaterialTheme.typography.bodySmall.copy(color = p.onSurface),
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${lec.progressPct}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = p.subjectColor(lec.subject),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
                if (overdueLectures.size > 5) {
                    Text(
                        text = "+ ${overdueLectures.size - 5} محاضرات أخرى",
                        style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                shape = RoundedCornerShape(p.buttonRadius),
                modifier = Modifier.testTag("confirm_reschedule_button")
            ) {
                Text("إعادة التوزيع الآن")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, p.border),
                shape = RoundedCornerShape(p.buttonRadius)
            ) {
                Text("لاحقاً", color = p.onSurfaceMuted)
            }
        }
    )
}

@Composable
fun InfoExplanationDialog(
    content: InfoDialogContent,
    onDismiss: () -> Unit
) {
    val p = PlannerTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        title = {
            Text(text = content.title, style = MaterialTheme.typography.titleLarge.copy(color = p.onSurface))
        },
        text = {
            Text(text = content.body, style = MaterialTheme.typography.bodyLarge.copy(color = p.onSurfaceMuted))
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                shape = RoundedCornerShape(p.buttonRadius)
            ) {
                Text("فهمت")
            }
        }
    )
}

@Composable
fun ConfirmResetDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val p = PlannerTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        title = {
            Text("إعادة ضبط كل التقدم؟", style = MaterialTheme.typography.titleLarge.copy(color = p.error))
        },
        text = {
            Text(
                "سيتم مسح علامات الخطوات والملاحظات وإعادة بناء الجدول الافتراضي. سنحفظ نسخة احتياطية سريعة تلقائياً قبل المسح يمكنك استرجاعها من الإعدادات.",
                style = MaterialTheme.typography.bodyMedium.copy(color = p.onSurfaceMuted)
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = p.error, contentColor = p.ground),
                shape = RoundedCornerShape(p.buttonRadius)
            ) {
                Text("نعم، إعادة ضبط")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = p.onSurfaceMuted)
            }
        }
    )
}
