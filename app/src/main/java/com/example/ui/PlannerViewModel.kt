package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ReproPlannerApp
import com.example.audio.SoundEffects
import com.example.data.AccentColorOption
import com.example.data.AppThemeStyle
import com.example.data.DaySchedule
import com.example.data.DefaultCatalog
import com.example.data.InfoDialogContent
import com.example.data.Lecture
import com.example.data.LectureSplit
import com.example.data.MistakeItem
import com.example.data.PlannerSettings
import com.example.data.PlannerTab
import com.example.data.QuestionItem
import com.example.data.ScheduleEngine
import com.example.data.StepKey
import com.example.data.StudyMode
import com.example.data.Subject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlannerUiState(
    val initialized: Boolean = false,
    val hasAutoJumpedToToday: Boolean = false,
    val showSplash: Boolean = true,
    val currentTab: PlannerTab = PlannerTab.TASKS,
    val showRequirements: Boolean = false,
    val showSettings: Boolean = false,
    val openWrongDrawerOnQuestions: Boolean = false,
    val solveLectureId: String? = null,
    val lectures: List<Lecture> = emptyList(),
    val schedule: List<DaySchedule> = emptyList(),
    val overdueLectures: List<Lecture> = emptyList(),
    val mistakes: List<MistakeItem> = emptyList(),
    val questions: List<QuestionItem> = emptyList(),
    val settings: PlannerSettings = PlannerSettings(),
    val activeDayIndex: Int = 0,
    val activeFocusId: String? = null,
    val pomoSecondsLeft: Int = 25 * 60,
    val pomoTotalSeconds: Int = 25 * 60,
    val pomoRunning: Boolean = false,
    val pomoStarted: Boolean = false,
    val pomoCardVisible: Boolean = false,
    val floatOrbVisible: Boolean = false,
    val floatOrbDismissed: Boolean = false,
    val editingLecture: Lecture? = null,
    val videoPlayerLectureId: String? = null,
    val showAddLectureDialog: Boolean = false,
    val showRescheduleDialog: Boolean = false,
    val showResetConfirm: Boolean = false,
    val infoDialog: InfoDialogContent? = null,
    val toastMessage: String? = null
)

class PlannerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ReproPlannerApp
    private val repo = app.repository
    val scheduler = app.notificationScheduler

    private val _uiState = MutableStateFlow(
        PlannerUiState(settings = com.example.ui.theme.SplashThemeCache.readSettings(application))
    )
    val uiState: StateFlow<PlannerUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var accumulatedSessionSecs = 0

    init {
        viewModelScope.launch {
            repo.ensureInitialized()
            val questions = repo.loadQuestionsBank()
            _uiState.update { it.copy(questions = questions) }
        }

        viewModelScope.launch {
            combine(
                repo.lecturesFlow,
                repo.scheduleFlow,
                repo.mistakesFlow,
                repo.settingsFlow
            ) { lectures, schedule, mistakes, settings ->
                QuadData(lectures, schedule, mistakes, settings)
            }.collect { (lectures, schedule, mistakes, settings) ->
                val overdue = if (schedule.isEmpty()) {
                    emptyList()
                } else {
                    ScheduleEngine.getOverdueLectures(schedule, lectures.associateBy { it.id })
                }
                _uiState.update { cur ->
                    val shouldJumpToday = !cur.hasAutoJumpedToToday && schedule.isNotEmpty()
                    val dayIdx = if (shouldJumpToday) {
                        ScheduleEngine.findTodayOrNearestIndex(schedule)
                    } else {
                        cur.activeDayIndex.coerceIn(0, (schedule.size - 1).coerceAtLeast(0))
                    }
                    val focusId = cur.activeFocusId?.takeIf { id -> lectures.any { it.id == id } }
                        ?: lectures.firstOrNull { !it.isDone }?.id
                        ?: lectures.firstOrNull()?.id
                    val focusLec = focusId?.let { id -> lectures.find { it.id == id } }
                    val targetPomoSecs = ((focusLec?.effectivePomodoroMins ?: 25).coerceIn(5, 180)) * 60
                    val shouldSyncPomo = (!cur.pomoRunning && !cur.pomoStarted) &&
                        (!cur.initialized || cur.activeFocusId != focusId || cur.pomoTotalSeconds != targetPomoSecs)
                    cur.copy(
                        initialized = true,
                        hasAutoJumpedToToday = cur.hasAutoJumpedToToday || shouldJumpToday,
                        lectures = lectures,
                        schedule = schedule,
                        overdueLectures = overdue,
                        mistakes = mistakes,
                        settings = settings,
                        activeDayIndex = dayIdx,
                        activeFocusId = focusId,
                        pomoTotalSeconds = if (shouldSyncPomo) targetPomoSecs else cur.pomoTotalSeconds,
                        pomoSecondsLeft = if (shouldSyncPomo) targetPomoSecs else cur.pomoSecondsLeft
                    )
                }
            }
        }
    }

    private data class QuadData(
        val lectures: List<Lecture>,
        val schedule: List<DaySchedule>,
        val mistakes: List<MistakeItem>,
        val settings: PlannerSettings
    )

    fun dismissSplash() {
        _uiState.update { it.copy(showSplash = false) }
    }

    fun selectTab(tab: PlannerTab) {
        if (_uiState.value.currentTab != tab || _uiState.value.showRequirements) {
            SoundEffects.playTabSwitch()
        }
        _uiState.update {
            it.copy(
                currentTab = tab,
                showRequirements = false,
                openWrongDrawerOnQuestions = if (tab != PlannerTab.QUESTIONS) false else it.openWrongDrawerOnQuestions,
                solveLectureId = if (tab != PlannerTab.QUESTIONS) null else it.solveLectureId
            )
        }
    }

    fun openWrongDrawer() {
        SoundEffects.playSheetOpen()
        _uiState.update {
            it.copy(currentTab = PlannerTab.QUESTIONS, openWrongDrawerOnQuestions = true, solveLectureId = null, showRequirements = false)
        }
    }

    fun openQuestionsForLecture(lectureId: String) {
        SoundEffects.playTabSwitch()
        _uiState.update {
            it.copy(
                currentTab = PlannerTab.QUESTIONS,
                openWrongDrawerOnQuestions = false,
                solveLectureId = lectureId,
                showRequirements = false
            )
        }
    }

    fun completeMcqStepForLecture(lectureId: String, accuracyPct: Int) {
        viewModelScope.launch {
            val (newlyCompletedStep, completedAll) = repo.markStepComplete(lectureId, StepKey.MCQ)
            val muted = _uiState.value.settings.soundMuted
            if (completedAll) {
                SoundEffects.playComplete(muted)
                showToast("ممتاز! حققت $accuracyPct% — تم إنجاز المحاضرة بالكامل 🎉")
            } else if (newlyCompletedStep) {
                SoundEffects.playSubtask(StepKey.MCQ.index, muted)
                showToast("رائع! حققت $accuracyPct% — اكتملت مهمة الأسئلة تلقائياً ✓")
            }
        }
    }

    fun openDay(index: Int) {
        SoundEffects.playDaySwitch()
        _uiState.update {
            it.copy(
                activeDayIndex = index.coerceIn(0, (it.schedule.size - 1).coerceAtLeast(0)),
                currentTab = PlannerTab.TASKS,
                showRequirements = false
            )
        }
    }

    fun selectDayIndex(index: Int) {
        val clamped = index.coerceIn(0, (_uiState.value.schedule.size - 1).coerceAtLeast(0))
        if (clamped != _uiState.value.activeDayIndex) {
            SoundEffects.playDaySwitch()
        }
        _uiState.update {
            it.copy(activeDayIndex = clamped)
        }
    }

    fun jumpToday() {
        SoundEffects.playDaySwitch()
        _uiState.update {
            it.copy(activeDayIndex = ScheduleEngine.findTodayOrNearestIndex(it.schedule))
        }
    }

    fun toggleKpiVisible() {
        SoundEffects.playTap()
        viewModelScope.launch { repo.toggleKpiVisible() }
    }

    fun toggleDarkMode() {
        val nextDark = !_uiState.value.settings.isDarkMode
        SoundEffects.playThemeToggle(nextDark)
        com.example.ui.theme.SplashThemeCache.writeSettings(
            app,
            _uiState.value.settings.copy(isDarkMode = nextDark)
        )
        com.example.ui.theme.AppIconManager.applyNightMode(app, nextDark)
        viewModelScope.launch { repo.toggleDarkMode() }
    }

    fun setThemeStyle(style: AppThemeStyle) {
        SoundEffects.playColorSelect()
        viewModelScope.launch {
            repo.setThemeStyle(style)
            com.example.ui.theme.SplashThemeCache.writeSettings(app, _uiState.value.settings.copy(themeStyle = style))
        }
    }

    fun setAccentColor(accent: AccentColorOption) {
        SoundEffects.playColorSelect()
        viewModelScope.launch {
            repo.setAccentColor(accent)
            com.example.ui.theme.SplashThemeCache.writeSettings(app, _uiState.value.settings.copy(accentColor = accent))
            com.example.ui.theme.AppIconManager.markLauncherIconPending(app, accent)
            showToast("تم تغيير لون الثيم — ستتحدّث أيقونة التطبيق تلقائياً عند الخروج ✓")
        }
    }

    fun setVideoSpeed(speed: Double) {
        SoundEffects.playSpeedChange(speed)
        viewModelScope.launch { repo.setVideoSpeed(speed) }
    }

    fun toggleSoundMuted() {
        val nextMuted = !_uiState.value.settings.soundMuted
        SoundEffects.isMuted = nextMuted
        if (!nextMuted) {
            SoundEffects.playColorSelect(muted = false)
        }
        com.example.ui.theme.SplashThemeCache.writeSettings(
            app,
            _uiState.value.settings.copy(soundMuted = nextMuted)
        )
        viewModelScope.launch { repo.toggleSoundMuted() }
    }

    fun setSoundPack(pack: com.example.data.SoundPack) {
        SoundEffects.activePack = pack
        SoundEffects.previewPack(pack)
        com.example.ui.theme.SplashThemeCache.writeSettings(
            app,
            _uiState.value.settings.copy(soundPack = pack)
        )
        viewModelScope.launch { repo.setSoundPack(pack) }
    }

    fun toggleEffectMuted(effectKey: String) {
        val current = _uiState.value.settings.mutedEffectsSet.toMutableSet()
        val nowMuted = if (current.contains(effectKey)) {
            current.remove(effectKey)
            false
        } else {
            current.add(effectKey)
            true
        }
        val csv = current.sorted().joinToString(",")
        SoundEffects.mutedEffects = current
        com.example.ui.theme.SplashThemeCache.writeSettings(
            app,
            _uiState.value.settings.copy(mutedEffectsCsv = csv)
        )
        if (!nowMuted) SoundEffects.playTap()
        viewModelScope.launch { repo.toggleEffectMuted(effectKey) }
    }

    fun setEffectPack(effectKey: String, pack: com.example.data.SoundPack?) {
        val current = _uiState.value.settings.effectPacksMap.toMutableMap()
        if (pack == null) current.remove(effectKey) else current[effectKey] = pack
        val json = org.json.JSONObject().apply {
            current.forEach { (k, v) -> put(k, v.key) }
        }.toString()
        SoundEffects.effectPacks = current
        com.example.ui.theme.SplashThemeCache.writeSettings(
            app,
            _uiState.value.settings.copy(effectPacksJson = json)
        )
        viewModelScope.launch { repo.setEffectPack(effectKey, pack) }
    }

    fun switchMode(mode: StudyMode) {
        viewModelScope.launch {
            SoundEffects.playModeSwitch(_uiState.value.settings.soundMuted)
            repo.switchMode(mode)
            showToast("تم التحويل إلى: ${mode.labelAr}")
        }
    }

    fun toggleStep(lectureId: String, step: StepKey) {
        val current = _uiState.value.lectures.find { it.id == lectureId }
        val muted = _uiState.value.settings.soundMuted
        if (current != null) {
            val wasDone = current.isDone
            val nextVal = !current.isStepDone(step)
            val willCompleteAll = !wasDone && current.withStep(step, nextVal).isDone
            when {
                willCompleteAll -> SoundEffects.playComplete(muted)
                nextVal -> SoundEffects.playSubtask(step.index, muted)
                else -> SoundEffects.playUndo(muted)
            }
        }
        viewModelScope.launch {
            val (_, completedAll) = repo.toggleStep(lectureId, step)
            if (completedAll) {
                showToast("أحسنت! تم إنجاز المحاضرة بالكامل 🎉")
            }
        }
    }

    fun toggleAllDone(lectureId: String, targetDone: Boolean) {
        val muted = _uiState.value.settings.soundMuted
        if (targetDone) SoundEffects.playComplete(muted) else SoundEffects.playUndo(muted)
        viewModelScope.launch {
            repo.setLectureAllDone(lectureId, targetDone)
        }
    }

    fun updateLectureNote(lectureId: String, note: String) {
        SoundEffects.playSave()
        viewModelScope.launch {
            repo.updateLectureNote(lectureId, note)
            showToast("تم حفظ الملاحظة")
        }
    }

    fun setLectureConfidence(lectureId: String, stars: Int) {
        SoundEffects.playStar(stars)
        viewModelScope.launch { repo.setLectureConfidence(lectureId, stars) }
    }

    fun addMistake(subject: Subject, lectureId: String?, source: String, reason: String, text: String) {
        SoundEffects.playSave()
        viewModelScope.launch {
            repo.addMistake(subject, lectureId, source, reason, text)
            showToast("تمت الإضافة إلى دفتر الأخطاء")
        }
    }

    fun toggleMistakeResolved(id: String) {
        SoundEffects.playTap()
        viewModelScope.launch { repo.toggleMistakeResolved(id) }
    }

    fun deleteMistake(id: String) {
        SoundEffects.playDelete()
        viewModelScope.launch { repo.deleteMistake(id) }
    }

    // ===== Focus Studio Pomodoro Timer + Floating Orb =====
    fun selectFocusLecture(id: String) {
        SoundEffects.playTap()
        _uiState.update { st ->
            val lec = st.lectures.find { it.id == id }
            val targetSecs = ((lec?.effectivePomodoroMins ?: 25).coerceIn(5, 180)) * 60
            if (st.pomoRunning || st.pomoStarted) {
                st.copy(activeFocusId = id)
            } else {
                st.copy(
                    activeFocusId = id,
                    pomoTotalSeconds = targetSecs,
                    pomoSecondsLeft = targetSecs
                )
            }
        }
    }

    fun setLecturePomodoroMins(lectureId: String, mins: Int) {
        val safe = mins.coerceIn(5, 180)
        SoundEffects.playTap()
        _uiState.update { st ->
            if (st.activeFocusId == lectureId && !st.pomoRunning && !st.pomoStarted) {
                st.copy(pomoTotalSeconds = safe * 60, pomoSecondsLeft = safe * 60)
            } else {
                st
            }
        }
        viewModelScope.launch { repo.setLecturePomodoroMins(lectureId, safe) }
    }

    fun addQuizSeconds(lectureId: String?, subject: Subject, addSecs: Int) {
        if (addSecs <= 0) return
        viewModelScope.launch { repo.addQuizSeconds(lectureId, subject, addSecs) }
    }

    fun togglePomoRun() {
        val currentlyRunning = _uiState.value.pomoRunning
        if (currentlyRunning) {
            pausePomo()
        } else {
            startPomo()
        }
    }

    private fun startPomo() {
        SoundEffects.playPomoStart()
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                pomoRunning = true,
                pomoStarted = true,
                floatOrbDismissed = false,
                pomoSecondsLeft = if (it.pomoSecondsLeft <= 0) it.pomoTotalSeconds else it.pomoSecondsLeft
            )
        }
        timerJob = viewModelScope.launch {
            while (_uiState.value.pomoRunning && _uiState.value.pomoSecondsLeft > 0) {
                delay(1000L)
                accumulatedSessionSecs++
                if (accumulatedSessionSecs >= 60) {
                    val fid = _uiState.value.activeFocusId
                    accumulatedSessionSecs = 0
                    if (!fid.isNullOrBlank()) {
                        repo.addPomodoroMinutes(fid, 1)
                    }
                }
                _uiState.update { st ->
                    val next = (st.pomoSecondsLeft - 1).coerceAtLeast(0)
                    st.copy(pomoSecondsLeft = next)
                }
            }
            if (_uiState.value.pomoSecondsLeft <= 0 && _uiState.value.pomoRunning) {
                _uiState.update {
                    it.copy(
                        pomoRunning = false,
                        pomoStarted = false,
                        floatOrbVisible = false
                    )
                }
                SoundEffects.playComplete(_uiState.value.settings.soundMuted)
                showToast("انتهت جلسة التركيز! خذ استراحة قصيرة ☕")
            }
        }
    }

    private fun pausePomo() {
        SoundEffects.playPomoPause()
        timerJob?.cancel()
        _uiState.update { it.copy(pomoRunning = false) }
    }

    fun resetPomo() {
        SoundEffects.playPomoReset()
        timerJob?.cancel()
        accumulatedSessionSecs = 0
        _uiState.update {
            it.copy(
                pomoRunning = false,
                pomoStarted = false,
                floatOrbVisible = false,
                floatOrbDismissed = false,
                pomoSecondsLeft = it.pomoTotalSeconds
            )
        }
    }

    fun setPomoCardVisible(visible: Boolean) {
        if (_uiState.value.pomoCardVisible != visible) {
            _uiState.update { it.copy(pomoCardVisible = visible) }
        }
    }

    fun toggleFloatOrb() {
        SoundEffects.playTap()
        val next = !_uiState.value.floatOrbVisible
        _uiState.update {
            it.copy(floatOrbVisible = next, floatOrbDismissed = false)
        }
        if (next && _uiState.value.pomoCardVisible) {
            showToast("مرّر بعيداً عن المربع أو انتقل لتبويب آخر لتظهر الدائرة العائمة")
        }
    }

    fun dismissFloatOrb() {
        resetPomo()
        showToast("تم إغلاق المؤقت وإعادة ضبطه")
    }

    // ===== Dialogs & Sheets =====
    fun setShowSettings(visible: Boolean) {
        if (visible) SoundEffects.playSheetOpen() else SoundEffects.playTap()
        _uiState.update { it.copy(showSettings = visible) }
    }

    fun setShowRequirements(visible: Boolean) {
        if (visible) SoundEffects.playSheetOpen() else SoundEffects.playTap()
        _uiState.update { it.copy(showRequirements = visible, showSettings = false) }
    }

    fun toggleRequirement(id: String) {
        SoundEffects.playTap()
        viewModelScope.launch { repo.toggleRequirement(id) }
    }

    fun openAddLecture() {
        SoundEffects.playSheetOpen()
        _uiState.update { it.copy(editingLecture = null, showAddLectureDialog = true) }
    }

    fun openEditLecture(lecture: Lecture) {
        SoundEffects.playSheetOpen()
        _uiState.update { it.copy(editingLecture = lecture, showAddLectureDialog = true) }
    }

    fun closeLectureDialog() {
        SoundEffects.playTap()
        _uiState.update { it.copy(editingLecture = null, showAddLectureDialog = false) }
    }

    fun openVideoPlayer(lectureId: String) {
        SoundEffects.playSheetOpen()
        _uiState.update { it.copy(videoPlayerLectureId = lectureId) }
    }

    fun closeVideoPlayer() {
        _uiState.update { it.copy(videoPlayerLectureId = null) }
    }

    fun saveLocalVideoUri(lectureId: String, uri: String) {
        viewModelScope.launch {
            repo.saveLocalVideoUri(lectureId, uri)
            showToast("تم ربط الفيديو المحفوظ على جهازك ✓")
        }
    }

    fun saveVideoProgress(lectureId: String, lastSec: Int, watchedSecs: Int) {
        viewModelScope.launch {
            repo.saveVideoProgress(lectureId, lastSec, watchedSecs)
        }
    }

    fun saveLectureSplits(lectureId: String, splits: List<LectureSplit>) {
        viewModelScope.launch {
            repo.saveLectureSplits(lectureId, splits)
        }
    }

    fun saveLectureLink(lectureId: String, link: String) {
        viewModelScope.launch {
            repo.saveLectureLink(lectureId, link)
            showToast("تم حفظ رابط الفيديو ✓")
        }
    }

    fun saveLecture(
        subject: Subject,
        title: String,
        hours: Double,
        minHours: Double,
        pagesRef: String,
        link: String,
        pomodoroMins: Int = 0
    ) {
        SoundEffects.playSave()
        val editingId = _uiState.value.editingLecture?.id
        viewModelScope.launch {
            repo.addOrUpdateLecture(editingId, subject, title, hours, minHours, pagesRef, link, pomodoroMins)
            _uiState.update { it.copy(editingLecture = null, showAddLectureDialog = false) }
            showToast(if (editingId == null) "تمت إضافة المحاضرة وإعادة الجدولة" else "تم حفظ التعديلات")
        }
    }

    fun deleteEditingLecture() {
        val editingId = _uiState.value.editingLecture?.id ?: return
        SoundEffects.playDelete()
        viewModelScope.launch {
            repo.deleteLecture(editingId)
            _uiState.update { it.copy(editingLecture = null, showAddLectureDialog = false) }
            showToast("تم حذف المحاضرة")
        }
    }

    fun setShowRescheduleDialog(visible: Boolean) {
        if (visible) SoundEffects.playSheetOpen()
        _uiState.update { it.copy(showRescheduleDialog = visible) }
    }

    fun confirmSmartReschedule() {
        SoundEffects.playComplete()
        viewModelScope.launch {
            val rebuilt = repo.smartRescheduleFromToday()
            _uiState.update {
                it.copy(
                    showRescheduleDialog = false,
                    activeDayIndex = ScheduleEngine.findTodayOrNearestIndex(rebuilt)
                )
            }
            showToast("تمت إعادة توزيع المتأخرات بدءاً من اليوم ✓")
        }
    }

    fun showInfo(key: String) {
        val info = DefaultCatalog.INFO_TEXTS[key] ?: return
        SoundEffects.playSheetOpen()
        _uiState.update { it.copy(infoDialog = info) }
    }

    fun dismissInfo() {
        _uiState.update { it.copy(infoDialog = null) }
    }

    fun setShowResetConfirm(visible: Boolean) {
        if (visible) SoundEffects.playSheetOpen()
        _uiState.update { it.copy(showResetConfirm = visible) }
    }

    fun confirmResetAll() {
        SoundEffects.playUndo()
        viewModelScope.launch {
            repo.resetAll()
            val refreshed = repo.settingsFlow.firstOrNull() ?: _uiState.value.settings
            com.example.ui.theme.AppIconManager.applySystemTheme(app, refreshed)
            _uiState.update {
                it.copy(
                    showResetConfirm = false,
                    showSettings = false,
                    hasAutoJumpedToToday = false
                )
            }
            showToast("تمت إعادة الضبط مع حفظ نسخة احتياطية")
        }
    }

    fun updateDatesAndHours(startDate: String, examDate: String, normalStart: String, normalEnd: String) {
        SoundEffects.playSave()
        viewModelScope.launch {
            repo.updateDatesAndHours(startDate, examDate, normalStart, normalEnd)
            _uiState.update { it.copy(hasAutoJumpedToToday = false) }
            showToast("تم تحديث التواريخ وإعادة بناء الجدول")
        }
    }

    fun updateNotificationSettings(
        notificationsEnabled: Boolean,
        leadTimeMinutes: Int,
        alsoAlertAtStart: Boolean,
        morningSummaryEnabled: Boolean,
        morningSummaryHour: Int,
        morningSummaryMinute: Int
    ) {
        SoundEffects.playSave()
        viewModelScope.launch {
            repo.updateNotificationSettings(
                notificationsEnabled = notificationsEnabled,
                leadTimeMinutes = leadTimeMinutes,
                alsoAlertAtStart = alsoAlertAtStart,
                morningSummaryEnabled = morningSummaryEnabled,
                morningSummaryHour = morningSummaryHour,
                morningSummaryMinute = morningSummaryMinute
            )
            showToast("تم حفظ وتحديث مواعيد الإشعارات المخصصة ✓")
        }
    }

    suspend fun exportBackupJson(): String = repo.exportBackupJson()

    fun importBackupJson(raw: String) {
        viewModelScope.launch {
            val ok = repo.importBackupJson(raw)
            if (ok) {
                val refreshed = repo.settingsFlow.firstOrNull() ?: _uiState.value.settings
                com.example.ui.theme.AppIconManager.applySystemTheme(app, refreshed)
            }
            showToast(if (ok) "تم استيراد النسخة الاحتياطية بنجاح ✓" else "تعذّر قراءة ملف النسخة الاحتياطية")
        }
    }

    fun restoreLatestSnapshot() {
        viewModelScope.launch {
            val ok = repo.restoreLatestSnapshot()
            if (ok) {
                val refreshed = repo.settingsFlow.firstOrNull() ?: _uiState.value.settings
                com.example.ui.theme.AppIconManager.applySystemTheme(app, refreshed)
            }
            showToast(if (ok) "تم استرجاع آخر نسخة احتياطية ✓" else "لا توجد نسخة احتياطية محفوظة بعد")
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
