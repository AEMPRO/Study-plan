package com.example.data

import com.example.notifications.NotificationScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlannerRepository(
    private val dao: PlannerDao,
    private val prefs: PreferencesStore,
    private val scheduler: NotificationScheduler
) {
    val lecturesFlow: Flow<List<Lecture>> = dao.observeLectures().map { list -> list.map { it.toDomain() } }

    val scheduleFlow: Flow<List<DaySchedule>> = dao.observeScheduleSlots().map { list ->
        list.map { it.toDomain() }.groupToDays()
    }

    val settingsFlow: Flow<PlannerSettings> = prefs.settingsFlow

    suspend fun getSettings(): PlannerSettings = prefs.getSettings()
    suspend fun getLectures(): List<Lecture> = dao.getLecturesSnapshot().map { it.toDomain() }
    suspend fun getSchedule(): List<DaySchedule> = dao.getScheduleSlotsSnapshot().map { it.toDomain() }.groupToDays()

    private fun seedLectures(): List<Lecture> = DefaultCatalog.LECTURES.mapIndexed { idx, seed ->
        Lecture(
            id = seed.id,
            subject = seed.subject,
            title = seed.title,
            hours = seed.hours,
            normalHours = seed.normalHours,
            minHours = seed.minHours,
            pagesRef = seed.pagesRef,
            link = seed.link,
            extraLinks = seed.extraLinks,
            orderIndex = idx
        )
    }

    suspend fun ensureInitialized() {
        val currentLectures = dao.getLecturesSnapshot()
        val settings = prefs.getSettings()
        val currentSchedule = dao.getScheduleSlotsSnapshot()

        if (currentLectures.isEmpty()) {
            val fresh = seedLectures()
            val builtDays = ScheduleEngine.buildSchedule(fresh, settings)
            val flatSlots = builtDays.flatMap { it.allSlots }.map { it.toEntity() }
            dao.resetAll(fresh.map { it.toEntity() }, flatSlots)
            scheduler.rescheduleAll(builtDays, fresh, settings)
            return
        }

        // Sync catalog titles/order if needed while preserving user progress
        val byId = currentLectures.associateBy { it.id }
        val expectedIds = DefaultCatalog.LECTURES.map { it.id }
        val catalogChanged = currentLectures.size != DefaultCatalog.LECTURES.size ||
            currentLectures.map { it.id } != expectedIds

        val merged = DefaultCatalog.LECTURES.mapIndexed { idx, seed ->
            val existing = byId[seed.id]
            if (existing != null) {
                existing.toDomain().copy(
                    title = seed.title,
                    pagesRef = seed.pagesRef,
                    link = seed.link,
                    extraLinks = seed.extraLinks,
                    orderIndex = idx
                )
            } else {
                Lecture(
                    id = seed.id,
                    subject = seed.subject,
                    title = seed.title,
                    hours = seed.hours,
                    normalHours = seed.normalHours,
                    minHours = seed.minHours,
                    pagesRef = seed.pagesRef,
                    link = seed.link,
                    extraLinks = seed.extraLinks,
                    orderIndex = idx
                )
            }
        }

        if (catalogChanged || currentSchedule.isEmpty()) {
            dao.upsertLectures(merged.map { it.toEntity() })
            val prevDays = currentSchedule.map { it.toDomain() }.groupToDays()
            val rebuilt = ScheduleEngine.buildSchedule(merged, settings, prevDays)
            dao.replaceSchedule(rebuilt.flatMap { it.allSlots }.map { it.toEntity() })
            scheduler.rescheduleAll(rebuilt, merged, settings)
        } else {
            val days = currentSchedule.map { it.toDomain() }.groupToDays()
            scheduler.rescheduleAll(days, merged, settings)
        }
    }

    suspend fun toggleStep(lectureId: String, step: StepKey): Pair<Boolean, Boolean> {
        val entity = dao.getLectureById(lectureId) ?: return Pair(false, false)
        val current = entity.toDomain()
        val wasDone = current.isDone
        val nextVal = !current.isStepDone(step)
        val updated = current.withStep(step, nextVal)
        dao.upsertLecture(updated.toEntity())

        val isNowDone = updated.isDone
        val settings = prefs.getSettings()
        val lectures = getLectures()
        var days = getSchedule()

        if (wasDone && !isNowDone) {
            days = ScheduleEngine.buildSchedule(lectures, settings, days)
            dao.replaceSchedule(days.flatMap { it.allSlots }.map { it.toEntity() })
        }

        scheduler.rescheduleAll(days, lectures, settings)
        return Pair(nextVal, isNowDone && !wasDone)
    }

    suspend fun setLectureAllDone(lectureId: String, targetDone: Boolean): Boolean {
        val entity = dao.getLectureById(lectureId) ?: return false
        val current = entity.toDomain()
        val wasDone = current.isDone
        val updated = current.copy(
            videoDone = targetDone,
            summaryDone = targetDone,
            bookDone = targetDone,
            mcqDone = targetDone
        )
        dao.upsertLecture(updated.toEntity())

        val settings = prefs.getSettings()
        val lectures = getLectures()
        var days = getSchedule()
        if (wasDone && !targetDone) {
            days = ScheduleEngine.buildSchedule(lectures, settings, days)
            dao.replaceSchedule(days.flatMap { it.allSlots }.map { it.toEntity() })
        }
        scheduler.rescheduleAll(days, lectures, settings)
        return true
    }

    suspend fun switchMode(mode: StudyMode) {
        prefs.update { it.copy(mode = mode) }
        rebuildWithCurrentState()
    }

    suspend fun updateDatesAndHours(
        startDate: String,
        examDate: String,
        normalStart: String,
        normalEnd: String
    ) {
        val safeExam = if (examDate < startDate) startDate else examDate
        prefs.update {
            it.copy(
                startDate = startDate,
                examDate = safeExam,
                normalStart = normalStart,
                normalEnd = normalEnd
            )
        }
        rebuildWithCurrentState()
    }

    suspend fun toggleSoundMuted() {
        prefs.update { it.copy(soundMuted = !it.soundMuted) }
    }

    suspend fun updateNotificationSettings(
        notificationsEnabled: Boolean,
        leadTimeMinutes: Int,
        alsoAlertAtStart: Boolean,
        morningSummaryEnabled: Boolean,
        morningSummaryHour: Int,
        morningSummaryMinute: Int
    ) {
        prefs.update {
            it.copy(
                notificationsEnabled = notificationsEnabled,
                leadTimeMinutes = leadTimeMinutes,
                alsoAlertAtStart = alsoAlertAtStart,
                morningSummaryEnabled = morningSummaryEnabled,
                morningSummaryHour = morningSummaryHour,
                morningSummaryMinute = morningSummaryMinute
            )
        }
        val settings = prefs.getSettings()
        scheduler.rescheduleAll(getSchedule(), getLectures(), settings)
    }

    suspend fun rescheduleNotificationsNow() {
        scheduler.rescheduleAll(getSchedule(), getLectures(), prefs.getSettings())
    }

    suspend fun rebuildWithCurrentState(): List<DaySchedule> {
        val settings = prefs.getSettings()
        val lectures = getLectures()
        val prevDays = getSchedule()
        val rebuilt = ScheduleEngine.buildSchedule(lectures, settings, prevDays)
        dao.replaceSchedule(rebuilt.flatMap { it.allSlots }.map { it.toEntity() })
        scheduler.rescheduleAll(rebuilt, lectures, settings)
        return rebuilt
    }

    suspend fun resetAll() {
        val defaults = PlannerSettings()
        prefs.update { defaults }
        val fresh = seedLectures()
        val rebuilt = ScheduleEngine.buildSchedule(fresh, defaults)
        dao.resetAll(fresh.map { it.toEntity() }, rebuilt.flatMap { it.allSlots }.map { it.toEntity() })
        scheduler.rescheduleAll(rebuilt, fresh, defaults)
    }
}
