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
    val showSplash: Boolean = true,
    val currentTab: PlannerTab = PlannerTab.TASKS,
    val showRequirements: Boolean = false,
    val showSettings: Boolean = false,
    val openWrongDrawerOnQuestions: Boolean = false,
    val solveLectureId: String? = null,
    val lectures: List<Lecture> = emptyList(),
    val schedule: List<DaySchedule> = emptyList(),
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
) {
    val overdueLectures: List<Lecture>
        get() = ScheduleEngine.getOverdueLectures(schedule, lectures.associateBy { it.id })
}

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
                _uiState.update { cur ->
                    val dayIdx = if (!cur.initialized && schedule.isNotEmpty()) {
                        ScheduleEngine.findTodayOrNearestIndex(schedule)
                    } else {
                        cur.activeDayIndex.coerceIn(0, (schedule.size - 1).coerceAtLeast(0))
                    }
                    val focusId = cur.activeFocusId?.takeIf { id -> lectures.any { it.id == id } }
                        ?: lectures.firstOrNull { !it.isDone }?.id
                        ?: lectures.firstOrNull()?.id
                    cur.copy(
                        initialized = true,
                        lectures = lectures,
                        schedule = schedule,
                        mistakes = mistakes,
                        settings = settings,
                        activeDayIndex = dayIdx,
                        activeFocusId = focusId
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
        _uiState.update {
            it.copy(currentTab = PlannerTab.QUESTIONS, openWrongDrawerOnQuestions = true, solveLectureId = null, showRequirements = false)
        }
    }

    fun openQuestionsForLecture(lectureId: String) {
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
        _uiState.update {
            it.copy(
                activeDayIndex = index.coerceIn(0, (it.schedule.size - 1).coerceAtLeast(0)),
                currentTab = PlannerTab.TASKS,
                showRequirements = false
            )
        }
    }

    fun selectDayIndex(index: Int) {
        _uiState.update {
            it.copy(activeDayIndex = index.coerceIn(0, (it.schedule.size - 1).coerceAtLeast(0)))
        }
    }

    fun jumpToday() {
        _uiState.update {
            it.copy(activeDayIndex = ScheduleEngine.findTodayOrNearestIndex(it.schedule))
        }
    }

    fun toggleKpiVisible() {
        viewModelScope.launch { repo.toggleKpiVisible() }
    }

    fun toggleDarkMode() {
        val nextDark = !_uiState.value.settings.isDarkMode
        com.example.ui.theme.SplashThemeCache.writeSettings(
            app,
            _uiState.value.settings.copy(isDarkMode = nextDark)
        )
        com.example.ui.theme.AppIconManager.applyNightMode(app, nextDark)
        viewModelScope.launch { repo.toggleDarkMode() }
    }

    fun setThemeStyle(style: AppThemeStyle) {
        viewModelScope.launch {
            repo.setThemeStyle(style)
            com.example.ui.theme.SplashThemeCache.writeSettings(app, _uiState.value.settings.copy(themeStyle = style))
        }
    }

    fun setAccentColor(accent: AccentColorOption) {
        viewModelScope.launch {
            repo.setAccentColor(accent)
            com.example.ui.theme.SplashThemeCache.writeSettings(app, _uiState.value.settings.copy(accentColor = accent))
            com.example.ui.theme.AppIconManager.markLauncherIconPending(app, accent)
            showToast("تم تغيير لون الثيم — ستتحدّث أيقونة التطبيق تلقائياً عند الخروج ✓")
        }
    }

    fun setVideoSpeed(speed: Double) {
        viewModelScope.launch { repo.setVideoSpeed(speed) }
    }

    fun toggleSoundMuted() {
        viewModelScope.launch { repo.toggleSoundMuted() }
    }

    fun switchMode(mode: StudyMode) {
        viewModelScope.launch {
            SoundEffects.playModeSwitch(_uiState.value.settings.soundMuted)
            repo.switchMode(mode)
            showToast("تم التحويل إلى: ${mode.labelAr}")
        }
    }

    fun toggleStep(lectureId: String, step: StepKey) {
        viewModelScope.launch {
            val (nextVal, completedAll) = repo.toggleStep(lectureId, step)
            val muted = _uiState.value.settings.soundMuted
            when {
                completedAll -> {
                    SoundEffects.playComplete(muted)
                    showToast("أحسنت! تم إنجاز المحاضرة بالكامل 🎉")
                }
                nextVal -> SoundEffects.playSubtask(step.index, muted)
                else -> SoundEffects.playUndo(muted)
            }
        }
    }

    fun toggleAllDone(lectureId: String, targetDone: Boolean) {
        viewModelScope.launch {
            repo.setLectureAllDone(lectureId, targetDone)
            val muted = _uiState.value.settings.soundMuted
            if (targetDone) SoundEffects.playComplete(muted) else SoundEffects.playUndo(muted)
        }
    }

    fun updateLectureNote(lectureId: String, note: String) {
        viewModelScope.launch {
            repo.updateLectureNote(lectureId, note)
            showToast("تم حفظ الملاحظة")
        }
    }

    fun setLectureConfidence(lectureId: String, stars: Int) {
        viewModelScope.launch { repo.setLectureConfidence(lectureId, stars) }
    }

    fun addMistake(subject: Subject, lectureId: String?, source: String, reason: String, text: String) {
        viewModelScope.launch {
            repo.addMistake(subject, lectureId, source, reason, text)
            showToast("تمت الإضافة إلى دفتر الأخطاء")
        }
    }

    fun toggleMistakeResolved(id: String) {
        viewModelScope.launch { repo.toggleMistakeResolved(id) }
    }

    fun deleteMistake(id: String) {
        viewModelScope.launch { repo.deleteMistake(id) }
    }

    // ===== Focus Studio Pomodoro Timer + Floating Orb =====
    fun selectFocusLecture(id: String) {
        _uiState.update { it.copy(activeFocusId = id) }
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
        timerJob?.cancel()
        _uiState.update { it.copy(pomoRunning = false) }
    }

    fun resetPomo() {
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
        _uiState.update { it.copy(showSettings = visible) }
    }

    fun setShowRequirements(visible: Boolean) {
        _uiState.update { it.copy(showRequirements = visible, showSettings = false) }
    }

    fun toggleRequirement(id: String) {
        viewModelScope.launch { repo.toggleRequirement(id) }
    }

    fun openAddLecture() {
        _uiState.update { it.copy(editingLecture = null, showAddLectureDialog = true) }
    }

    fun openEditLecture(lecture: Lecture) {
        _uiState.update { it.copy(editingLecture = lecture, showAddLectureDialog = true) }
    }

    fun closeLectureDialog() {
        _uiState.update { it.copy(editingLecture = null, showAddLectureDialog = false) }
    }

    fun openVideoPlayer(lectureId: String) {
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

    fun saveLecture(subject: Subject, title: String, hours: Double, minHours: Double, pagesRef: String, link: String) {
        val editingId = _uiState.value.editingLecture?.id
        viewModelScope.launch {
            repo.addOrUpdateLecture(editingId, subject, title, hours, minHours, pagesRef, link)
            _uiState.update { it.copy(editingLecture = null, showAddLectureDialog = false) }
            showToast(if (editingId == null) "تمت إضافة المحاضرة وإعادة الجدولة" else "تم حفظ التعديلات")
        }
    }

    fun deleteEditingLecture() {
        val editingId = _uiState.value.editingLecture?.id ?: return
        viewModelScope.launch {
            repo.deleteLecture(editingId)
            _uiState.update { it.copy(editingLecture = null, showAddLectureDialog = false) }
            showToast("تم حذف المحاضرة")
        }
    }

    fun setShowRescheduleDialog(visible: Boolean) {
        _uiState.update { it.copy(showRescheduleDialog = visible) }
    }

    fun confirmSmartReschedule() {
        viewModelScope.launch {
            repo.smartRescheduleFromToday()
            _uiState.update { it.copy(showRescheduleDialog = false) }
            showToast("تمت إعادة توزيع المتأخرات بدءاً من اليوم ✓")
        }
    }

    fun showInfo(key: String) {
        val info = DefaultCatalog.INFO_TEXTS[key] ?: return
        _uiState.update { it.copy(infoDialog = info) }
    }

    fun dismissInfo() {
        _uiState.update { it.copy(infoDialog = null) }
    }

    fun setShowResetConfirm(visible: Boolean) {
        _uiState.update { it.copy(showResetConfirm = visible) }
    }

    fun confirmResetAll() {
        viewModelScope.launch {
            repo.resetAll()
            val refreshed = repo.settingsFlow.firstOrNull() ?: _uiState.value.settings
            com.example.ui.theme.AppIconManager.applySystemTheme(app, refreshed)
            _uiState.update { it.copy(showResetConfirm = false, showSettings = false) }
            showToast("تمت إعادة الضبط مع حفظ نسخة احتياطية")
        }
    }

    fun updateDatesAndHours(startDate: String, examDate: String, normalStart: String, normalEnd: String) {
        viewModelScope.launch {
            repo.updateDatesAndHours(startDate, examDate, normalStart, normalEnd)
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
