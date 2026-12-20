package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffects
import com.example.data.CalendarMode
import com.example.data.DaySchedule
import com.example.data.Lecture
import com.example.data.PlannerRepository
import com.example.data.PlannerSettings
import com.example.data.PlannerTab
import com.example.data.ScheduleEngine
import com.example.data.StepKey
import com.example.data.StudyMode
import com.example.data.Subject
import com.example.data.TimetableLayout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlannerUiState(
    val isLoading: Boolean = true,
    val settings: PlannerSettings = PlannerSettings(),
    val lectures: List<Lecture> = emptyList(),
    val schedule: List<DaySchedule> = emptyList(),
    val activeTab: PlannerTab = PlannerTab.TASKS,
    val activeDayIndex: Int = 0,
    val timetableLayout: TimetableLayout = TimetableLayout.VERTICAL,
    val calendarMode: CalendarMode = CalendarMode.MONTH,
    val expandedMainCards: Set<String> = emptySet(),
    val openSubtasks: Set<String> = emptySet(),
    val openStatsSubjects: Set<Subject> = emptySet(),
    val doneSectionCollapsed: Boolean = false,
    val isSettingsOpen: Boolean = false
) {
    val lecturesById: Map<String, Lecture> get() = lectures.associateBy { it.id }
    val safeDayIndex: Int get() = if (schedule.isEmpty()) 0 else activeDayIndex.coerceIn(0, schedule.lastIndex)
    val activeDay: DaySchedule
        get() = schedule.getOrNull(safeDayIndex)
            ?: DaySchedule(settings.startDate, isExamDay = false, slots = emptyList(), doneSlots = emptyList())
}

private data class LocalViewState(
    val initialized: Boolean = false,
    val activeTab: PlannerTab = PlannerTab.TASKS,
    val activeDayIndex: Int = 0,
    val timetableLayout: TimetableLayout = TimetableLayout.VERTICAL,
    val calendarMode: CalendarMode = CalendarMode.MONTH,
    val expandedMainCards: Set<String> = emptySet(),
    val openSubtasks: Set<String> = emptySet(),
    val openStatsSubjects: Set<Subject> = emptySet(),
    val doneSectionCollapsed: Boolean = false,
    val isSettingsOpen: Boolean = false
)

class PlannerViewModel(
    private val repository: PlannerRepository
) : ViewModel() {

    private val localState = MutableStateFlow(LocalViewState())

    val uiState: StateFlow<PlannerUiState> = combine(
        repository.settingsFlow,
        repository.lecturesFlow,
        repository.scheduleFlow,
        localState
    ) { settings, lectures, schedule, local ->
        val safeIdx = if (schedule.isEmpty()) 0 else local.activeDayIndex.coerceIn(0, schedule.lastIndex)
        PlannerUiState(
            isLoading = !local.initialized || (schedule.isEmpty() && lectures.isEmpty()),
            settings = settings,
            lectures = lectures,
            schedule = schedule,
            activeTab = local.activeTab,
            activeDayIndex = safeIdx,
            timetableLayout = local.timetableLayout,
            calendarMode = local.calendarMode,
            expandedMainCards = local.expandedMainCards,
            openSubtasks = local.openSubtasks,
            openStatsSubjects = local.openStatsSubjects,
            doneSectionCollapsed = local.doneSectionCollapsed,
            isSettingsOpen = local.isSettingsOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlannerUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            val schedule = repository.getSchedule()
            val todayIdx = ScheduleEngine.findTodayOrNearestIndex(schedule)
            localState.update { it.copy(initialized = true, activeDayIndex = todayIdx) }
        }
    }

    fun selectTab(tab: PlannerTab) {
        localState.update { it.copy(activeTab = tab) }
    }

    fun stepDay(delta: Int) {
        val maxIdx = (uiState.value.schedule.size - 1).coerceAtLeast(0)
        localState.update { st ->
            st.copy(activeDayIndex = (st.activeDayIndex + delta).coerceIn(0, maxIdx))
        }
    }

    fun openDay(dayIndex: Int) {
        val maxIdx = (uiState.value.schedule.size - 1).coerceAtLeast(0)
        localState.update {
            it.copy(
                activeDayIndex = dayIndex.coerceIn(0, maxIdx),
                activeTab = PlannerTab.TASKS
            )
        }
    }

    fun selectTimetableLayout(layout: TimetableLayout) {
        localState.update { it.copy(timetableLayout = layout) }
    }

    fun selectCalendarMode(mode: CalendarMode) {
        localState.update { it.copy(calendarMode = mode) }
    }

    fun toggleMainCard(lectureId: String) {
        localState.update { st ->
            val next = if (st.expandedMainCards.contains(lectureId)) {
                st.expandedMainCards - lectureId
            } else {
                st.expandedMainCards + lectureId
            }
            st.copy(expandedMainCards = next)
        }
    }

    fun toggleSubtasks(lectureId: String) {
        localState.update { st ->
            val next = if (st.openSubtasks.contains(lectureId)) {
                st.openSubtasks - lectureId
            } else {
                st.openSubtasks + lectureId
            }
            st.copy(openSubtasks = next)
        }
    }

    fun toggleDoneSection() {
        localState.update { it.copy(doneSectionCollapsed = !it.doneSectionCollapsed) }
    }

    fun toggleSubjectAccordion(subject: Subject) {
        localState.update { st ->
            val next = if (st.openStatsSubjects.contains(subject)) {
                st.openStatsSubjects - subject
            } else {
                st.openStatsSubjects + subject
            }
            st.copy(openStatsSubjects = next)
        }
    }

    fun openSettings() {
        localState.update { it.copy(isSettingsOpen = true) }
    }

    fun closeSettings() {
        localState.update { it.copy(isSettingsOpen = false) }
    }

    fun toggleStep(lectureId: String, step: StepKey) {
        val muted = uiState.value.settings.soundMuted
        viewModelScope.launch {
            val (nextVal, justCompletedLecture) = repository.toggleStep(lectureId, step)
            when {
                justCompletedLecture -> SoundEffects.playComplete(muted)
                nextVal -> SoundEffects.playSubtask(step.index, muted)
                else -> SoundEffects.playUndo(muted)
            }
        }
    }

    fun toggleMarkAllLecture(lectureId: String) {
        val current = uiState.value.lecturesById[lectureId] ?: return
        val muted = uiState.value.settings.soundMuted
        val targetDone = !current.isDone
        viewModelScope.launch {
            repository.setLectureAllDone(lectureId, targetDone)
            if (targetDone) {
                SoundEffects.playComplete(muted)
            } else {
                SoundEffects.playUndo(muted)
                // Keep focus on the day that now holds the rescheduled lecture if needed
                val days = repository.getSchedule()
                val curIdx = localState.value.activeDayIndex.coerceIn(0, (days.size - 1).coerceAtLeast(0))
                val curDay = days.getOrNull(curIdx)
                if (curDay == null || curDay.slots.none { it.lectureId == lectureId }) {
                    val found = days.indexOfFirst { d -> d.slots.any { it.lectureId == lectureId } }
                    if (found >= 0) localState.update { it.copy(activeDayIndex = found) }
                }
            }
        }
    }

    fun switchMode(mode: StudyMode) {
        val muted = uiState.value.settings.soundMuted
        if (uiState.value.settings.mode == mode) return
        viewModelScope.launch {
            repository.switchMode(mode)
            SoundEffects.playModeSwitch(muted)
        }
    }

    fun toggleSoundMuted() {
        viewModelScope.launch {
            repository.toggleSoundMuted()
        }
    }

    fun rebuildSchedule(
        startDate: String,
        examDate: String,
        normalStart: String,
        normalEnd: String
    ) {
        viewModelScope.launch {
            repository.updateDatesAndHours(startDate, examDate, normalStart, normalEnd)
            val days = repository.getSchedule()
            localState.update {
                it.copy(activeDayIndex = ScheduleEngine.findTodayOrNearestIndex(days))
            }
        }
    }

    fun resetAll() {
        viewModelScope.launch {
            repository.resetAll()
            localState.update {
                it.copy(
                    activeDayIndex = 0,
                    activeTab = PlannerTab.TASKS,
                    expandedMainCards = emptySet(),
                    openSubtasks = emptySet(),
                    doneSectionCollapsed = false
                )
            }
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
            repository.updateNotificationSettings(
                notificationsEnabled = notificationsEnabled,
                leadTimeMinutes = leadTimeMinutes,
                alsoAlertAtStart = alsoAlertAtStart,
                morningSummaryEnabled = morningSummaryEnabled,
                morningSummaryHour = morningSummaryHour,
                morningSummaryMinute = morningSummaryMinute
            )
        }
    }

    fun rescheduleNotificationsOnPermissionGranted() {
        viewModelScope.launch {
            repository.rescheduleNotificationsNow()
        }
    }

    class Factory(private val repository: PlannerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlannerViewModel(repository) as T
        }
    }
}
