package com.example.data

import android.content.Context
import com.example.notifications.NotificationScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class PlannerRepository(
    private val context: Context,
    private val dao: PlannerDao,
    private val prefs: PreferencesStore,
    private val scheduler: NotificationScheduler
) {
    private val alarmScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var pendingAlarmJob: Job? = null

    private fun scheduleAlarmsAsync(
        days: List<DaySchedule>,
        lectures: List<Lecture>,
        settings: PlannerSettings,
        delayMs: Long = 120L
    ) {
        pendingAlarmJob?.cancel()
        pendingAlarmJob = alarmScope.launch {
            if (delayMs > 0L) delay(delayMs)
            runCatching { scheduler.rescheduleAll(days, lectures, settings) }
        }
    }
    val lecturesFlow: Flow<List<Lecture>> = dao.observeLectures().map { list -> list.map { it.toDomain() } }

    val scheduleFlow: Flow<List<DaySchedule>> = dao.observeScheduleSlots().map { list ->
        list.map { it.toDomain() }.groupToDays()
    }

    val mistakesFlow: Flow<List<MistakeItem>> = dao.observeMistakes().map { list ->
        list.map { it.toDomain() }
    }

    val settingsFlow: Flow<PlannerSettings> = prefs.settingsFlow

    suspend fun getSettings(): PlannerSettings = prefs.getSettings()
    suspend fun getLectures(): List<Lecture> = dao.getLecturesSnapshot().map { it.toDomain() }
    suspend fun getSchedule(): List<DaySchedule> = dao.getScheduleSlotsSnapshot().map { it.toDomain() }.groupToDays()
    suspend fun getMistakes(): List<MistakeItem> = dao.getMistakesSnapshot().map { it.toDomain() }

    suspend fun loadQuestionsBank(): List<QuestionItem> = withContext(Dispatchers.IO) {
        AssetCatalogLoader.loadQuestionsFromAssets(context)
    }

    private fun seedLectures(): List<Lecture> {
        val seeds = AssetCatalogLoader.loadLecturesFromAssets(context)
        return seeds.mapIndexed { idx, seed ->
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

    suspend fun ensureInitialized() {
        val currentLectures = dao.getLecturesSnapshot()
        val settings = prefs.getSettings()
        val currentSchedule = dao.getScheduleSlotsSnapshot()

        if (!prefs.hasSeededMistakes()) {
            val existingMistakes = dao.getMistakesSnapshot()
            if (existingMistakes.isEmpty()) {
                dao.upsertMistakes(DefaultCatalog.SEED_MISTAKES.map { it.toEntity() })
            }
            prefs.markSeededMistakes()
        }

        if (currentLectures.isEmpty()) {
            val fresh = seedLectures()
            val builtDays = ScheduleEngine.buildSchedule(fresh, settings)
            val flatSlots = builtDays.flatMap { it.allSlots }.map { it.toEntity() }
            dao.resetAll(
                lectures = fresh.map { it.toEntity() },
                slots = flatSlots,
                mistakes = DefaultCatalog.SEED_MISTAKES.map { it.toEntity() }
            )
            scheduleAlarmsAsync(builtDays, fresh, settings, delayMs = 400L)
            return
        }

        if (currentSchedule.isEmpty()) {
            val domainLectures = currentLectures.map { it.toDomain() }
            val rebuilt = ScheduleEngine.buildSchedule(domainLectures, settings)
            dao.replaceSchedule(rebuilt.flatMap { it.allSlots }.map { it.toEntity() })
            scheduleAlarmsAsync(rebuilt, domainLectures, settings, delayMs = 400L)
        } else {
            val domainLectures = currentLectures.map { it.toDomain() }
            val days = currentSchedule.map { it.toDomain() }.groupToDays()
            scheduleAlarmsAsync(days, domainLectures, settings, delayMs = 600L)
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

        scheduleAlarmsAsync(days, lectures, settings)
        return Pair(nextVal, isNowDone && !wasDone)
    }

    suspend fun markStepComplete(lectureId: String, step: StepKey): Pair<Boolean, Boolean> {
        val entity = dao.getLectureById(lectureId) ?: return Pair(false, false)
        val current = entity.toDomain()
        if (current.isStepDone(step)) return Pair(false, false)
        val wasDone = current.isDone
        val updated = current.withStep(step, true)
        dao.upsertLecture(updated.toEntity())

        val isNowDone = updated.isDone
        val settings = prefs.getSettings()
        val lectures = getLectures()
        val days = getSchedule()
        scheduleAlarmsAsync(days, lectures, settings)
        return Pair(true, isNowDone && !wasDone)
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
        scheduleAlarmsAsync(days, lectures, settings)
        return true
    }

    suspend fun addOrUpdateLecture(
        id: String?,
        subject: Subject,
        title: String,
        hours: Double,
        minHours: Double,
        pagesRef: String,
        link: String,
        pomodoroMins: Int = 0
    ) {
        saveSnapshot()
        val currentList = getLectures()
        val safeHours = hours.coerceIn(0.5, 20.0)
        val safeMin = minHours.coerceIn(0.5, safeHours)
        val safePomo = if (pomodoroMins <= 0) 0 else pomodoroMins.coerceIn(5, 180)
        if (id.isNullOrBlank()) {
            val newId = "${subject.key.take(3).lowercase()}-${UUID.randomUUID().toString().take(6)}"
            val lecture = Lecture(
                id = newId,
                subject = subject,
                title = title.trim(),
                hours = safeHours,
                normalHours = safeHours,
                minHours = safeMin,
                pagesRef = pagesRef.trim(),
                link = link.trim(),
                extraLinks = emptyList(),
                orderIndex = (currentList.maxOfOrNull { it.orderIndex } ?: -1) + 1,
                pomodoroMins = safePomo
            )
            dao.upsertLecture(lecture.toEntity())
        } else {
            val existing = dao.getLectureById(id)?.toDomain() ?: return
            dao.upsertLecture(
                existing.copy(
                    subject = subject,
                    title = title.trim(),
                    hours = safeHours,
                    normalHours = safeHours,
                    minHours = safeMin,
                    pagesRef = pagesRef.trim(),
                    link = link.trim(),
                    pomodoroMins = safePomo
                ).toEntity()
            )
        }
        rebuildWithCurrentState()
    }

    suspend fun deleteLecture(id: String) {
        saveSnapshot()
        dao.deleteLectureById(id)
        rebuildWithCurrentState()
    }

    suspend fun updateLectureNote(lectureId: String, note: String) {
        val existing = dao.getLectureById(lectureId)?.toDomain() ?: return
        dao.upsertLecture(existing.copy(note = note).toEntity())
    }

    suspend fun setLectureConfidence(lectureId: String, stars: Int) {
        val existing = dao.getLectureById(lectureId)?.toDomain() ?: return
        val next = if (existing.confidence == stars) 0 else stars.coerceIn(0, 5)
        dao.upsertLecture(existing.copy(confidence = next).toEntity())
    }

    suspend fun addPomodoroMinutes(lectureId: String, addMins: Int) {
        if (addMins <= 0) return
        val existing = dao.getLectureById(lectureId)?.toDomain() ?: return
        dao.upsertLecture(existing.copy(actualMins = existing.actualMins + addMins).toEntity())
    }

    suspend fun saveVideoProgress(lectureId: String, lastSec: Int, watchedSecs: Int) {
        val existing = dao.getLectureById(lectureId)?.toDomain() ?: return
        dao.upsertLecture(
            existing.copy(
                videoLastSec = lastSec.coerceAtLeast(0),
                watchedSecs = maxOf(existing.watchedSecs, watchedSecs.coerceAtLeast(0))
            ).toEntity()
        )
    }

    suspend fun saveLocalVideoUri(lectureId: String, uriString: String) {
        val existing = dao.getLectureById(lectureId)?.toDomain() ?: return
        dao.upsertLecture(existing.copy(localVideoUri = uriString).toEntity())
    }

    suspend fun saveLectureSplits(lectureId: String, splits: List<LectureSplit>) {
        val existing = dao.getLectureById(lectureId)?.toDomain() ?: return
        dao.upsertLecture(existing.copy(splits = splits).toEntity())
    }

    suspend fun saveLectureLink(lectureId: String, link: String) {
        val existing = dao.getLectureById(lectureId)?.toDomain() ?: return
        dao.upsertLecture(existing.copy(link = link.trim()).toEntity())
    }

    suspend fun setLecturePomodoroMins(lectureId: String, mins: Int) {
        val existing = dao.getLectureById(lectureId)?.toDomain() ?: return
        val safe = if (mins <= 0) 0 else mins.coerceIn(5, 180)
        dao.upsertLecture(existing.copy(pomodoroMins = safe).toEntity())
    }

    suspend fun addQuizSeconds(lectureId: String?, subject: Subject, addSecs: Int) {
        if (addSecs <= 0) return
        if (!lectureId.isNullOrBlank()) {
            val existing = dao.getLectureById(lectureId)?.toDomain()
            if (existing != null) {
                dao.upsertLecture(existing.copy(quizSecs = existing.quizSecs + addSecs).toEntity())
                return
            }
        }
        // Track unlinked question-solving time at the subject level
        prefs.update { cur ->
            val map = cur.subjectQuizSecsMap.toMutableMap()
            map[subject.key] = (map[subject.key] ?: 0) + addSecs
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v) }
            cur.copy(subjectQuizSecsJson = obj.toString())
        }
    }

    suspend fun addMistake(
        subject: Subject,
        lectureId: String?,
        source: String,
        reason: String,
        text: String
    ) {
        if (text.isBlank()) return
        val item = MistakeItem(
            id = "m-${UUID.randomUUID().toString().take(8)}",
            subject = subject,
            lectureId = lectureId,
            source = source,
            reason = reason.ifBlank { "نسيان" },
            text = text.trim(),
            resolved = false,
            createdAt = System.currentTimeMillis()
        )
        dao.upsertMistake(item.toEntity())
    }

    suspend fun toggleMistakeResolved(id: String) {
        val list = dao.getMistakesSnapshot()
        val found = list.find { it.id == id } ?: return
        dao.upsertMistake(found.copy(resolved = !found.resolved))
    }

    suspend fun deleteMistake(id: String) {
        dao.deleteMistakeById(id)
    }

    suspend fun switchMode(mode: StudyMode) {
        prefs.update { it.copy(mode = mode) }
        rebuildWithCurrentState()
    }

    suspend fun setThemeStyle(style: AppThemeStyle) {
        prefs.update { it.copy(themeStyle = style) }
        rescheduleNotificationsNow()
    }

    suspend fun setAccentColor(accent: AccentColorOption) {
        prefs.update { it.copy(accentColor = accent) }
        rescheduleNotificationsNow()
    }

    suspend fun toggleDarkMode() {
        prefs.update { it.copy(isDarkMode = !it.isDarkMode) }
    }

    suspend fun setVideoSpeed(speed: Double) {
        prefs.update { it.copy(videoSpeed = speed) }
        rebuildWithCurrentState()
    }

    suspend fun toggleKpiVisible() {
        prefs.update { it.copy(kpiVisible = !it.kpiVisible) }
    }

    suspend fun toggleRequirement(reqId: String) {
        prefs.update { current ->
            val next = current.reqChecks.toMutableSet()
            if (!next.add(reqId)) next.remove(reqId)
            current.copy(reqChecksCsv = next.joinToString(","))
        }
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

    suspend fun setSoundPack(pack: SoundPack) {
        prefs.update { it.copy(soundPack = pack) }
    }

    suspend fun toggleEffectMuted(effectKey: String) {
        prefs.update { cur ->
            val set = cur.mutedEffectsSet.toMutableSet()
            if (!set.add(effectKey)) set.remove(effectKey)
            cur.copy(mutedEffectsCsv = set.joinToString(","))
        }
    }

    suspend fun setEffectPack(effectKey: String, pack: SoundPack?) {
        prefs.update { cur ->
            val obj = runCatching { JSONObject(cur.effectPacksJson.ifBlank { "{}" }) }.getOrDefault(JSONObject())
            if (pack == null) {
                obj.remove(effectKey)
            } else {
                obj.put(effectKey, pack.key)
            }
            cur.copy(effectPacksJson = obj.toString())
        }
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
        rescheduleNotificationsNow()
    }

    suspend fun smartRescheduleFromToday(): List<DaySchedule> {
        saveSnapshot()
        val settings = prefs.getSettings()
        val lectures = getLectures()
        val prevDays = getSchedule()
        val rebuilt = ScheduleEngine.buildSchedule(
            lectures = lectures,
            settings = settings,
            previousSchedule = prevDays,
            fromTodayOnly = true
        )
        dao.replaceSchedule(rebuilt.flatMap { it.allSlots }.map { it.toEntity() })
        scheduleAlarmsAsync(rebuilt, lectures, settings, delayMs = 80L)
        return rebuilt
    }

    suspend fun rescheduleNotificationsNow() {
        scheduleAlarmsAsync(getSchedule(), getLectures(), prefs.getSettings(), delayMs = 0L)
    }

    suspend fun rebuildWithCurrentState(): List<DaySchedule> {
        val settings = prefs.getSettings()
        val lectures = getLectures()
        val prevDays = getSchedule()
        val rebuilt = ScheduleEngine.buildSchedule(lectures, settings, prevDays)
        dao.replaceSchedule(rebuilt.flatMap { it.allSlots }.map { it.toEntity() })
        scheduleAlarmsAsync(rebuilt, lectures, settings, delayMs = 150L)
        return rebuilt
    }

    suspend fun saveSnapshot() {
        prefs.saveSnapshotJson(exportBackupJson())
    }

    suspend fun restoreLatestSnapshot(): Boolean {
        val json = prefs.getSnapshotJson() ?: return false
        return importBackupJson(json)
    }

    suspend fun exportBackupJson(): String {
        val settings = prefs.getSettings()
        val lectures = getLectures()
        val mistakes = getMistakes()
        val root = JSONObject()
        root.put("version", 2)
        root.put(
            "settings",
            JSONObject().apply {
                put("mode", settings.mode.key)
                put("isDarkMode", settings.isDarkMode)
                put("themeStyle", settings.themeStyle.key)
                put("accentColor", settings.accentColor.key)
                put("videoSpeed", settings.videoSpeed)
                put("kpiVisible", settings.kpiVisible)
                put("reqChecksCsv", settings.reqChecksCsv)
                put("startDate", settings.startDate)
                put("examDate", settings.examDate)
                put("normalStart", settings.normalStart)
                put("normalEnd", settings.normalEnd)
                put("soundMuted", settings.soundMuted)
                put("soundPack", settings.soundPack.key)
                put("mutedEffectsCsv", settings.mutedEffectsCsv)
                put("effectPacksJson", settings.effectPacksJson)
                put("subjectQuizSecsJson", settings.subjectQuizSecsJson)
                put("notificationsEnabled", settings.notificationsEnabled)
                put("leadTimeMinutes", settings.leadTimeMinutes)
                put("alsoAlertAtStart", settings.alsoAlertAtStart)
                put("morningSummaryEnabled", settings.morningSummaryEnabled)
                put("morningSummaryHour", settings.morningSummaryHour)
                put("morningSummaryMinute", settings.morningSummaryMinute)
            }
        )
        val lecArr = JSONArray()
        lectures.forEach { lec ->
            lecArr.put(
                JSONObject().apply {
                    put("id", lec.id)
                    put("subject", lec.subject.key)
                    put("title", lec.title)
                    put("hours", lec.hours)
                    put("normalHours", lec.normalHours)
                    put("minHours", lec.minHours)
                    put("pagesRef", lec.pagesRef)
                    put("link", lec.link)
                    put("extraLinks", JSONArray(lec.extraLinks))
                    put("videoDone", lec.videoDone)
                    put("summaryDone", lec.summaryDone)
                    put("bookDone", lec.bookDone)
                    put("mcqDone", lec.mcqDone)
                    put("orderIndex", lec.orderIndex)
                    put("note", lec.note)
                    put("confidence", lec.confidence)
                    put("actualMins", lec.actualMins)
                    put("videoLastSec", lec.videoLastSec)
                    put("watchedSecs", lec.watchedSecs)
                    put("pomodoroMins", lec.pomodoroMins)
                    put("quizSecs", lec.quizSecs)
                }
            )
        }
        root.put("lectures", lecArr)
        val mArr = JSONArray()
        mistakes.forEach { m ->
            mArr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("subject", m.subject.key)
                    put("lectureId", m.lectureId ?: "")
                    put("source", m.source)
                    put("reason", m.reason)
                    put("text", m.text)
                    put("resolved", m.resolved)
                    put("createdAt", m.createdAt)
                }
            )
        }
        root.put("mistakes", mArr)
        return root.toString(2)
    }

    suspend fun importBackupJson(raw: String): Boolean = try {
        val root = JSONObject(raw)
        val sObj = root.optJSONObject("settings")
        if (sObj != null) {
            prefs.update { cur ->
                cur.copy(
                    mode = StudyMode.fromKey(sObj.optString("mode", cur.mode.key)),
                    isDarkMode = sObj.optBoolean("isDarkMode", cur.isDarkMode),
                    themeStyle = AppThemeStyle.fromKey(sObj.optString("themeStyle", cur.themeStyle.key)),
                    accentColor = AccentColorOption.fromKey(sObj.optString("accentColor", cur.accentColor.key)),
                    videoSpeed = sObj.optDouble("videoSpeed", cur.videoSpeed),
                    kpiVisible = sObj.optBoolean("kpiVisible", cur.kpiVisible),
                    reqChecksCsv = sObj.optString("reqChecksCsv", cur.reqChecksCsv),
                    startDate = sObj.optString("startDate", cur.startDate),
                    examDate = sObj.optString("examDate", cur.examDate),
                    normalStart = sObj.optString("normalStart", cur.normalStart),
                    normalEnd = sObj.optString("normalEnd", cur.normalEnd),
                    soundMuted = sObj.optBoolean("soundMuted", cur.soundMuted),
                    soundPack = SoundPack.fromKey(sObj.optString("soundPack", cur.soundPack.key)),
                    mutedEffectsCsv = sObj.optString("mutedEffectsCsv", cur.mutedEffectsCsv),
                    effectPacksJson = sObj.optString("effectPacksJson", cur.effectPacksJson),
                    subjectQuizSecsJson = sObj.optString("subjectQuizSecsJson", cur.subjectQuizSecsJson),
                    notificationsEnabled = sObj.optBoolean("notificationsEnabled", cur.notificationsEnabled),
                    leadTimeMinutes = sObj.optInt("leadTimeMinutes", cur.leadTimeMinutes),
                    alsoAlertAtStart = sObj.optBoolean("alsoAlertAtStart", cur.alsoAlertAtStart),
                    morningSummaryEnabled = sObj.optBoolean("morningSummaryEnabled", cur.morningSummaryEnabled),
                    morningSummaryHour = sObj.optInt("morningSummaryHour", cur.morningSummaryHour),
                    morningSummaryMinute = sObj.optInt("morningSummaryMinute", cur.morningSummaryMinute)
                )
            }
        }
        val lectures = mutableListOf<Lecture>()
        val lecArr = root.optJSONArray("lectures")
        if (lecArr != null) {
            for (i in 0 until lecArr.length()) {
                val o = lecArr.optJSONObject(i) ?: continue
                val extra = mutableListOf<String>()
                val exArr = o.optJSONArray("extraLinks")
                if (exArr != null) {
                    for (j in 0 until exArr.length()) {
                        val u = exArr.optString(j)
                        if (u.isNotBlank()) extra.add(u)
                    }
                }
                lectures.add(
                    Lecture(
                        id = o.optString("id"),
                        subject = Subject.fromKey(o.optString("subject")),
                        title = o.optString("title"),
                        hours = o.optDouble("hours", 4.0),
                        normalHours = o.optDouble("normalHours", 4.0),
                        minHours = o.optDouble("minHours", 2.5),
                        pagesRef = o.optString("pagesRef"),
                        link = o.optString("link"),
                        extraLinks = extra,
                        videoDone = o.optBoolean("videoDone"),
                        summaryDone = o.optBoolean("summaryDone"),
                        bookDone = o.optBoolean("bookDone"),
                        mcqDone = o.optBoolean("mcqDone"),
                        orderIndex = o.optInt("orderIndex", i),
                        note = o.optString("note"),
                        confidence = o.optInt("confidence"),
                        actualMins = o.optInt("actualMins"),
                        videoLastSec = o.optInt("videoLastSec"),
                        watchedSecs = o.optInt("watchedSecs"),
                        pomodoroMins = o.optInt("pomodoroMins"),
                        quizSecs = o.optInt("quizSecs")
                    )
                )
            }
        }
        val mistakes = mutableListOf<MistakeItem>()
        val mArr = root.optJSONArray("mistakes")
        if (mArr != null) {
            for (i in 0 until mArr.length()) {
                val o = mArr.optJSONObject(i) ?: continue
                mistakes.add(
                    MistakeItem(
                        id = o.optString("id", "m-$i"),
                        subject = Subject.fromKey(o.optString("subject")),
                        lectureId = o.optString("lectureId").ifBlank { null },
                        source = o.optString("source", "MCQ"),
                        reason = o.optString("reason", "نسيان"),
                        text = o.optString("text"),
                        resolved = o.optBoolean("resolved"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
        if (lectures.isNotEmpty()) {
            val settings = prefs.getSettings()
            val built = ScheduleEngine.buildSchedule(lectures, settings)
            dao.resetAll(
                lectures = lectures.map { it.toEntity() },
                slots = built.flatMap { it.allSlots }.map { it.toEntity() },
                mistakes = mistakes.map { it.toEntity() }
            )
            scheduleAlarmsAsync(built, lectures, settings, delayMs = 100L)
        }
        true
    } catch (_: Exception) {
        false
    }

    suspend fun resetAll() {
        saveSnapshot()
        val defaults = PlannerSettings()
        prefs.update { defaults }
        val fresh = seedLectures()
        val rebuilt = ScheduleEngine.buildSchedule(fresh, defaults)
        dao.resetAll(
            lectures = fresh.map { it.toEntity() },
            slots = rebuilt.flatMap { it.allSlots }.map { it.toEntity() },
            mistakes = DefaultCatalog.SEED_MISTAKES.map { it.toEntity() }
        )
        scheduleAlarmsAsync(rebuilt, fresh, defaults, delayMs = 100L)
    }
}
