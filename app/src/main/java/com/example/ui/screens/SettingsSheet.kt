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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Alarm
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
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.foundation.horizontalScroll
import com.example.data.AccentColorOption
import com.example.data.AppThemeStyle
import com.example.data.DateUtils
import com.example.data.PlannerSettings
import com.example.data.SoundEffectType
import com.example.data.SoundPack
import com.example.ui.components.AmebroCompanyLogo
import com.example.ui.components.StudioMotion
import com.example.ui.components.StudioPillChip
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.PlannerTheme
import com.example.ui.theme.buildAppPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: PlannerSettings,
    hasNotifPermission: Boolean,
    canScheduleExact: Boolean,
    onDismiss: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleSoundMuted: () -> Unit,
    onSelectSoundPack: (SoundPack) -> Unit = {},
    onToggleEffectMuted: (String) -> Unit = {},
    onSetEffectPack: (String, SoundPack?) -> Unit = { _, _ -> },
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
    var showSoundEffectsDetail by remember { mutableStateOf(false) }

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
        containerColor = p.ground,
        contentColor = p.onSurface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ===== Hero Header =====
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.primary.copy(alpha = if (p.isDark) 0.22f else 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = p.primary, modifier = Modifier.size(22.dp))
                        }
                        Column {
                            Text(
                                text = "الإعدادات",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    color = p.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "المظهر، الصوت، التنبيهات، والجدول",
                                style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = p.onSurfaceMuted)
                    }
                }

                // ===== Quick Action Tiles (2-Column) =====
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onAddLecture)
                            .testTag("settings_add_lecture_button"),
                        shape = RoundedCornerShape(18.dp),
                        color = p.primary
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(p.onPrimary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.PostAdd, contentDescription = null, tint = p.onPrimary, modifier = Modifier.size(19.dp))
                            }
                            Column {
                                Text(
                                    text = "محاضرة جديدة",
                                    style = MaterialTheme.typography.titleSmall.copy(color = p.onPrimary, fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "إضافة للجدول",
                                    style = MaterialTheme.typography.labelSmall.copy(color = p.onPrimary.copy(alpha = 0.8f), fontSize = 10.sp)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenRequirements),
                        shape = RoundedCornerShape(18.dp),
                        color = p.surface,
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(p.secondary.copy(alpha = if (p.isDark) 0.22f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Checklist, contentDescription = null, tint = p.secondary, modifier = Modifier.size(19.dp))
                            }
                            Column {
                                Text(
                                    text = "متطلبات التطبيق",
                                    style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface, fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "قائمة المراجعة",
                                    style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted, fontSize = 10.sp)
                                )
                            }
                        }
                    }
                }

                // ===== Group 1: Preferences (Dark Mode + Sound) =====
                SettingsGroupLabel(title = "التفضيلات السريعة")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = p.surface,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSwitchRow(
                            icon = if (settings.isDarkMode) Icons.Outlined.Bedtime else Icons.Outlined.WbSunny,
                            iconTint = p.primary,
                            title = if (settings.isDarkMode) "الوضع الليلي" else "الوضع النهاري",
                            subtitle = if (settings.isDarkMode) "مريح للعين أثناء المذاكرة ليلاً" else "مظهر نهاري مشرق وواضح",
                            checked = settings.isDarkMode,
                            onCheckedChange = { onToggleDarkMode() },
                            switchTestTag = "settings_dark_mode_switch"
                        )
                        HorizontalDivider(color = p.border.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 14.dp))
                        SettingsSwitchRow(
                            icon = if (settings.soundMuted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                            iconTint = if (settings.soundMuted) p.onSurfaceMuted else p.secondary,
                            title = if (settings.soundMuted) "المؤثرات الصوتية مكتومة" else "المؤثرات الصوتية",
                            subtitle = "اضغط على أي نمط بالأسفل للاستماع والاختيار",
                            checked = !settings.soundMuted,
                            onCheckedChange = { onToggleSoundMuted() },
                            switchTestTag = "settings_sound_switch"
                        )
                        HorizontalDivider(color = p.border.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 14.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "نغمة المؤثرات",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = p.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = settings.soundPack.labelAr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = p.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                            SoundPack.entries.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { pack ->
                                        val selected = settings.soundPack == pack
                                        val packIcon = when (pack) {
                                            SoundPack.PLAYFUL -> Icons.AutoMirrored.Outlined.VolumeUp
                                            SoundPack.CLASSIC_ACOUSTIC -> Icons.Outlined.GraphicEq
                                            SoundPack.PIANO_MINIMAL -> Icons.Outlined.MusicNote
                                            SoundPack.RETRO_ARCADE -> Icons.Outlined.SportsEsports
                                        }
                                        val cardBg by animateColorAsState(
                                            targetValue = if (selected) p.primarySoft else p.surfaceAlt,
                                            animationSpec = tween(140),
                                            label = "packBg"
                                        )
                                        val cardBorder by animateColorAsState(
                                            targetValue = if (selected) p.primary else p.border,
                                            animationSpec = tween(140),
                                            label = "packBorder"
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onSelectSoundPack(pack) }
                                                .testTag("sound_pack_${pack.key}"),
                                            shape = RoundedCornerShape(14.dp),
                                            color = cardBg,
                                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, cardBorder)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Icon(
                                                        imageVector = packIcon,
                                                        contentDescription = null,
                                                        tint = if (selected) p.primary else p.onSurfaceMuted,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    if (selected) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(18.dp)
                                                                .clip(CircleShape)
                                                                .background(p.primary),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = null,
                                                                tint = p.onPrimary,
                                                                modifier = Modifier.size(11.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = pack.labelAr,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        color = if (selected) p.primary else p.onSurface,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = pack.descAr,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = p.onSurfaceMuted,
                                                        fontSize = 9.5.sp
                                                    ),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = p.border.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 14.dp))
                        val customCount = remember(settings.mutedEffectsCsv, settings.effectPacksJson) {
                            (settings.mutedEffectsSet + settings.effectPacksMap.keys).size
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { showSoundEffectsDetail = !showSoundEffectsDetail }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("settings_per_effect_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(p.primary.copy(alpha = if (p.isDark) 0.18f else 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Tune, contentDescription = null, tint = p.primary, modifier = Modifier.size(18.dp))
                                }
                                Column {
                                    Text(
                                        text = "تخصيص كل مؤثر صوتي على حدة",
                                        style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = if (customCount > 0) "مُخصّص: $customCount مؤثر (كتم أو تغيير نغمة)" else "كتم أو تغيير نغمة مؤثر معين فقط",
                                        style = MaterialTheme.typography.labelSmall.copy(color = if (customCount > 0) p.primary else p.onSurfaceMuted, fontSize = 10.sp)
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showSoundEffectsDetail) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (showSoundEffectsDetail) "طي" else "توسيع",
                                tint = p.onSurfaceMuted
                            )
                        }
                        AnimatedVisibility(visible = showSoundEffectsDetail) {
                            val mutedSet = settings.mutedEffectsSet
                            val packsMap = settings.effectPacksMap
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SoundEffectType.entries.forEach { effect ->
                                    val isEffMuted = mutedSet.contains(effect.key)
                                    val overridePack = packsMap[effect.key]
                                    val effectivePack = overridePack ?: settings.soundPack
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = p.surfaceAlt,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isEffMuted || overridePack != null) p.primary.copy(alpha = 0.45f) else p.border.copy(alpha = 0.7f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = effect.labelAr,
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            color = if (isEffMuted) p.onSurfaceMuted else p.onSurface,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = if (isEffMuted) "مكتوم" else if (overridePack != null) "نغمة خاصة: ${overridePack.labelAr}" else effect.descAr,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = if (overridePack != null && !isEffMuted) p.primary else p.onSurfaceMuted,
                                                            fontSize = 10.sp
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = { com.example.audio.SoundEffects.previewEffect(effect, effectivePack) },
                                                        modifier = Modifier.testTag("preview_effect_${effect.key}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.PlayArrow,
                                                            contentDescription = "معاينة ${effect.labelAr}",
                                                            tint = p.primary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                    Switch(
                                                        checked = !isEffMuted,
                                                        onCheckedChange = { onToggleEffectMuted(effect.key) },
                                                        colors = SwitchDefaults.colors(
                                                            checkedTrackColor = p.primary,
                                                            checkedThumbColor = p.onPrimary
                                                        ),
                                                        modifier = Modifier.testTag("mute_effect_${effect.key}")
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                val isDefault = overridePack == null
                                                Surface(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable {
                                                            onSetEffectPack(effect.key, null)
                                                            com.example.audio.SoundEffects.previewEffect(effect, settings.soundPack)
                                                        },
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (isDefault) p.primary else p.surface,
                                                    border = BorderStroke(1.dp, if (isDefault) p.primary else p.border)
                                                ) {
                                                    Text(
                                                        text = "الافتراضي",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = if (isDefault) p.onPrimary else p.onSurfaceMuted,
                                                            fontWeight = if (isDefault) FontWeight.Bold else FontWeight.Medium,
                                                            fontSize = 10.sp
                                                        ),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                                SoundPack.entries.forEach { pack ->
                                                    val chosen = overridePack == pack
                                                    val shortName = when (pack) {
                                                        SoundPack.PLAYFUL -> "مرح"
                                                        SoundPack.CLASSIC_ACOUSTIC -> "أكوستيك"
                                                        SoundPack.PIANO_MINIMAL -> "بيانو"
                                                        SoundPack.RETRO_ARCADE -> "أركيد"
                                                    }
                                                    Surface(
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .clickable {
                                                                onSetEffectPack(effect.key, pack)
                                                                com.example.audio.SoundEffects.previewEffect(effect, pack)
                                                            },
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = if (chosen) p.primary else p.surface,
                                                        border = BorderStroke(1.dp, if (chosen) p.primary else p.border)
                                                    ) {
                                                        Text(
                                                            text = shortName,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                color = if (chosen) p.onPrimary else p.onSurface,
                                                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                                                fontSize = 10.sp
                                                            ),
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ===== Group 2: Appearance (8 Accent Swatches + 2-Col Visual Theme Cards) =====
                SettingsGroupLabel(icon = Icons.Outlined.Palette, title = "الألوان ونمط الثيم")

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = p.surface,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "لون التمييز والأيقونة",
                                style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = settings.accentColor.labelAr,
                                style = MonoBadgeStyle.copy(color = p.primary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                        val rows = AccentColorOption.entries.chunked(4)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    rowItems.forEach { opt ->
                                        val selected = settings.accentColor == opt
                                        val swatchScale by animateFloatAsState(
                                            targetValue = if (selected) 1.08f else 0.96f,
                                            animationSpec = StudioMotion.bouncySpring(),
                                            label = "swatchScale"
                                        )
                                        val ringColor by animateColorAsState(
                                            targetValue = if (selected) Color(opt.swatchHex) else Color.Transparent,
                                            animationSpec = tween(200),
                                            label = "swatchRing"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(50.dp)
                                                .graphicsLayer {
                                                    scaleX = swatchScale
                                                    scaleY = swatchScale
                                                }
                                                .clip(CircleShape)
                                                .border(
                                                    width = if (selected) 2.5.dp else 0.dp,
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
                                                    .background(Color(opt.swatchHex)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = selected,
                                                    enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.5f),
                                                    exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.5f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "مُفعّل",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2-Column Visual Theme Style Mini-Preview Cards
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeStyle.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { style ->
                                val selected = settings.themeStyle == style
                                val preview = remember(style, settings.accentColor, settings.isDarkMode) {
                                    buildAppPalette(style = style, accent = settings.accentColor, isDark = settings.isDarkMode)
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectThemeStyle(style) }
                                        .testTag("theme_style_${style.key}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = p.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) p.primary else p.border
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        // Mini theme preview mockup
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(preview.ground)
                                                .border(1.dp, preview.border, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 7.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(preview.primary)
                                                )
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(34.dp)
                                                            .height(4.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(preview.onSurface.copy(alpha = 0.72f))
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .width(22.dp)
                                                            .height(3.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(preview.onSurfaceMuted.copy(alpha = 0.45f))
                                                    )
                                                }
                                            }
                                            if (selected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(p.primary),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = p.onPrimary, modifier = Modifier.size(11.dp))
                                                }
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = if (style == AppThemeStyle.DEFAULT) "Focus Studio" else style.labelEn,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    color = if (selected) p.primary else p.onSurface,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = style.descriptionAr,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = p.onSurfaceMuted,
                                                    fontSize = 10.sp
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ===== Group 3: Smart Notifications =====
                SettingsGroupLabel(icon = Icons.Outlined.NotificationsActive, title = "الإشعارات الذكية")

                if (!hasNotifPermission) {
                    Button(
                        onClick = onRequestNotifPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = p.secondary, contentColor = Color.Black),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text("السماح بإرسال الإشعارات")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = p.surface,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsSwitchRow(
                            icon = Icons.Outlined.NotificationsActive,
                            iconTint = p.primary,
                            title = "تذكيرات المحاضرات",
                            subtitle = "تنبيه ذكي بدون استراحات مزعجة",
                            checked = notifEnabled,
                            onCheckedChange = { notifEnabled = it },
                            horizontalPadding = 0.dp
                        )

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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(p.secondary.copy(alpha = if (p.isDark) 0.18f else 0.13f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = p.secondary, modifier = Modifier.size(18.dp))
                                }
                                Column {
                                    Text("الملخص الصباحي", style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface))
                                    Text(
                                        text = "اضغط الساعة للتعديل",
                                        style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted, fontSize = 10.sp)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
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
                                    shape = RoundedCornerShape(999.dp),
                                    color = p.primarySoft,
                                    border = BorderStroke(1.dp, p.primary.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = DateUtils.fmtMin(morningHour * 60 + morningMinute),
                                        style = MonoBadgeStyle.copy(color = p.primary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Switch(
                                    checked = morningEnabled,
                                    onCheckedChange = { morningEnabled = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = p.primary, checkedThumbColor = p.onPrimary)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onSaveNotifications(notifEnabled, leadTime, alsoStart, morningEnabled, morningHour, morningMinute)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Text("حفظ التنبيهات")
                            }
                            OutlinedButton(
                                onClick = onTestNotification,
                                border = BorderStroke(1.dp, p.primary.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(44.dp).testTag("test_custom_notification_button")
                            ) {
                                Text("تجربة إشعار", color = p.primary)
                            }
                        }

                        if (!canScheduleExact) {
                            OutlinedButton(
                                onClick = onOpenExactAlarmSettings,
                                border = BorderStroke(1.dp, p.secondary.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.Alarm, contentDescription = null, tint = p.secondary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تفعيل المنبهات الدقيقة (اختياري)", color = p.secondary)
                            }
                        }
                    }
                }

                // ===== Group 4: Module Dates & Study Hours =====
                SettingsGroupLabel(icon = Icons.Outlined.CalendarToday, title = "التواريخ وساعات الوضع العادي")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = p.surface,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = startDate,
                                onValueChange = { startDate = it },
                                label = { Text("البداية") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = examDate,
                                onValueChange = { examDate = it },
                                label = { Text("الامتحان") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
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
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = normalEnd,
                                onValueChange = { normalEnd = it },
                                label = { Text("إلى الساعة") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = { onSaveDates(startDate, examDate, normalStart, normalEnd) },
                            colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text("حفظ وإعادة بناء الجدول")
                        }
                    }
                }

                // ===== Group 5: Backup & Reset =====
                SettingsGroupLabel(title = "النسخ الاحتياطي والبيانات")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackupTile(Icons.Outlined.CloudDownload, "تصدير", onExportBackup, Modifier.weight(1f))
                    BackupTile(Icons.Outlined.CloudUpload, "استيراد", onImportBackup, Modifier.weight(1f))
                    BackupTile(Icons.Outlined.History, "آخر نسخة", onRestoreSnapshot, Modifier.weight(1f))
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onResetAll),
                    shape = RoundedCornerShape(16.dp),
                    color = p.error.copy(alpha = if (p.isDark) 0.14f else 0.08f),
                    border = BorderStroke(1.dp, p.error.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = p.error, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "إعادة ضبط كل التقدم",
                            style = MaterialTheme.typography.labelLarge.copy(color = p.error, fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                    AmebroCompanyLogo(accentColor = p.primary, textColor = p.onSurfaceMuted, fontSizeSp = 14f)
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupLabel(title: String, icon: ImageVector? = null) {
    val p = PlannerTheme.palette
    Row(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = p.primary, modifier = Modifier.size(17.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                color = p.onSurfaceMuted,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String? = null,
    horizontalPadding: androidx.compose.ui.unit.Dp = 14.dp
) {
    val p = PlannerTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconTint.copy(alpha = if (p.isDark) 0.20f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface, fontWeight = FontWeight.SemiBold))
                Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted, fontSize = 10.sp))
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = p.primary, checkedThumbColor = p.onPrimary),
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
    }
}

@Composable
private fun BackupTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = p.primary, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = p.onSurface, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
    }
}
