package com.example.data

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ScheduleEngine {

    private data class MutableQueueItem(
        val seed: LectureSeed,
        val isRevision: Boolean,
        var remMins: Int
    )

    /**
     * Weighted remaining hours matching Focus Studio formula:
     * compressed = base - (base - floor) * compressRatio
     * videoAdjusted = compressed * (0.45 / videoSpeed + 0.55)
     * remaining = videoAdjusted * (1 - doneWeight)
     */
    fun effectiveHoursFor(
        lecture: Lecture,
        compressRatio: Double,
        videoSpeed: Double = 1.0
    ): Double {
        val base = if (lecture.normalHours > 0) lecture.normalHours else lecture.hours
        val floor = if (lecture.minHours > 0) lecture.minHours else max(1.5, ((base * 0.72) * 10).roundToInt() / 10.0)
        val compressed = base - (base - floor) * compressRatio
        val safeSpeed = videoSpeed.coerceIn(0.75, 3.0)
        val speedAdjusted = compressed * (StepKey.VIDEO.weight / safeSpeed + (1.0 - StepKey.VIDEO.weight))
        val remaining = speedAdjusted * (1.0 - lecture.doneWeight)
        return max(0.0, (remaining * 100.0).roundToInt() / 100.0)
    }

    fun remainingHoursFor(lecture: Lecture): Double {
        val rem = lecture.hours * (1.0 - lecture.doneWeight)
        return max(0.0, (rem * 100.0).roundToInt() / 100.0)
    }

    fun buildSchedule(
        lectures: List<Lecture>,
        settings: PlannerSettings,
        previousSchedule: List<DaySchedule> = emptyList(),
        fromTodayOnly: Boolean = false
    ): List<DaySchedule> {
        val mode = settings.mode
        val startM = if (mode == StudyMode.NORMAL) {
            DateUtils.parseHHMM(settings.normalStart, mode.defaultStartMin)
        } else {
            mode.defaultStartMin
        }
        val rawEndM = if (mode == StudyMode.NORMAL) {
            DateUtils.parseHHMM(settings.normalEnd, mode.defaultEndMin)
        } else {
            mode.defaultEndMin
        }
        val endM = if (rawEndM <= startM) rawEndM + 1440 else rawEndM

        val allDates = DateUtils.dateRange(settings.startDate, settings.examDate)
        val today = DateUtils.todayStr()
        val lecById = lectures.associateBy { it.id }

        val activeDates = if (fromTodayOnly) {
            allDates.filter { it >= today }.ifEmpty { listOf(allDates.last()) }
        } else {
            allDates
        }
        val studyDates = if (activeDates.size > 1) activeDates.dropLast(1) else activeDates

        val pastPreservedSlots = mutableMapOf<String, MutableList<ScheduleSlot>>()
        val pastPreservedDone = mutableMapOf<String, MutableList<ScheduleSlot>>()
        if (fromTodayOnly) {
            previousSchedule.filter { it.date < today && !it.isExamDay }.forEach { day ->
                val keptActive = day.slots.filter { sl ->
                    sl.type != SlotType.STUDY || (sl.lectureId?.let { lecById[it]?.isDone } == true)
                }
                val keptDone = day.doneSlots.filter { sl ->
                    sl.type != SlotType.STUDY || (sl.lectureId?.let { lecById[it]?.isDone } == true)
                }
                if (keptActive.isNotEmpty() || keptDone.isNotEmpty()) {
                    pastPreservedSlots[day.date] = keptActive.toMutableList()
                    pastPreservedDone[day.date] = keptDone.toMutableList()
                }
            }
        }

        val pendingItems = lectures
            .filter { !it.isDone }
            .mapNotNull { lec ->
                val eff = effectiveHoursFor(lec, mode.compressRatio, settings.videoSpeed)
                if (eff <= 0.0) null
                else MutableQueueItem(
                    seed = LectureSeed(
                        id = lec.id,
                        subject = lec.subject,
                        title = lec.title,
                        hours = eff,
                        normalHours = lec.normalHours,
                        minHours = lec.minHours,
                        pagesRef = lec.pagesRef,
                        link = lec.link,
                        extraLinks = lec.extraLinks
                    ),
                    isRevision = false,
                    remMins = max(30, (eff * 60.0).roundToInt())
                )
            }

        val revisionItems = DefaultCatalog.REVISION_TASKS.map { rev ->
            MutableQueueItem(
                seed = rev,
                isRevision = true,
                remMins = (rev.hours * 60.0).roundToInt()
            )
        }

        val queue = pendingItems + revisionItems
        val daysSlots = mutableMapOf<String, MutableList<ScheduleSlot>>()
        val daysDoneSlots = mutableMapOf<String, MutableList<ScheduleSlot>>()
        studyDates.forEach {
            daysSlots[it] = mutableListOf()
            daysDoneSlots[it] = mutableListOf()
        }

        var idx = 0
        for (date in studyDates) {
            var cur = startM
            var placed = false
            var order = 0
            val dayList = daysSlots[date] ?: continue
            while (idx < queue.size && cur < endM) {
                if (placed) {
                    if (cur + mode.breakMins + 30 > endM) break
                    dayList.add(
                        ScheduleSlot(
                            date = date,
                            type = SlotType.BREAK,
                            title = "استراحة",
                            startMin = cur,
                            endMin = cur + mode.breakMins,
                            mins = mode.breakMins,
                            orderIndex = order++
                        )
                    )
                    cur += mode.breakMins
                }
                val item = queue[idx]
                val avail = endM - cur
                if (avail < 45) break
                val take = min(avail, item.remMins)
                dayList.add(
                    ScheduleSlot(
                        date = date,
                        type = if (item.isRevision) SlotType.REVISION else SlotType.STUDY,
                        lectureId = item.seed.id,
                        subject = item.seed.subject,
                        title = item.seed.title,
                        startMin = cur,
                        endMin = cur + take,
                        mins = take,
                        orderIndex = order++
                    )
                )
                placed = true
                item.remMins -= take
                cur += take
                if (item.remMins <= 0) idx++
            }
        }

        // Preserve completed lecture slots on their original dates
        val keptIds = mutableSetOf<String>()
        if (fromTodayOnly) {
            pastPreservedSlots.values.flatten().forEach { it.lectureId?.let { id -> keptIds.add(id) } }
            pastPreservedDone.values.flatten().forEach { it.lectureId?.let { id -> keptIds.add(id) } }
        }
        previousSchedule.forEach { day ->
            if (fromTodayOnly && day.date < today) return@forEach
            day.allSlots.forEach { sl ->
                val lecId = sl.lectureId ?: return@forEach
                val lec = lecById[lecId] ?: return@forEach
                if (lec.isDone && sl.type == SlotType.STUDY) {
                    val targetDate = if (daysDoneSlots.containsKey(day.date)) day.date else studyDates.firstOrNull()
                    if (targetDate != null && keptIds.add("$lecId@$targetDate")) {
                        keptIds.add(lecId)
                        val list = daysDoneSlots.getOrPut(targetDate) { mutableListOf() }
                        list.add(
                            sl.copy(
                                id = 0L,
                                date = targetDate,
                                title = lec.title,
                                isArchivedDone = true,
                                orderIndex = list.size
                            )
                        )
                    }
                }
            }
        }

        lectures.filter { it.isDone && !keptIds.contains(it.id) }.forEach { lec ->
            val firstDate = studyDates.firstOrNull() ?: return@forEach
            val activeFirst = daysSlots[firstDate]?.firstOrNull()?.startMin ?: startM
            val mins = (lec.hours * 60.0).roundToInt()
            val list = daysDoneSlots.getOrPut(firstDate) { mutableListOf() }
            list.add(
                ScheduleSlot(
                    date = firstDate,
                    type = SlotType.STUDY,
                    lectureId = lec.id,
                    subject = lec.subject,
                    title = lec.title,
                    startMin = activeFirst,
                    endMin = activeFirst + mins,
                    mins = mins,
                    isArchivedDone = true,
                    orderIndex = list.size
                )
            )
        }

        val result = mutableListOf<DaySchedule>()
        if (fromTodayOnly) {
            (pastPreservedSlots.keys + pastPreservedDone.keys).toSortedSet().forEach { d ->
                result.add(
                    DaySchedule(
                        date = d,
                        isExamDay = false,
                        slots = pastPreservedSlots[d].orEmpty(),
                        doneSlots = pastPreservedDone[d].orEmpty()
                    )
                )
            }
        }

        studyDates.forEach { date ->
            result.add(
                DaySchedule(
                    date = date,
                    isExamDay = false,
                    slots = daysSlots[date].orEmpty(),
                    doneSlots = daysDoneSlots[date].orEmpty()
                )
            )
        }

        if (activeDates.size > 1) {
            val examDate = activeDates.last()
            result.add(
                DaySchedule(
                    date = examDate,
                    isExamDay = true,
                    slots = listOf(
                        ScheduleSlot(
                            date = examDate,
                            type = SlotType.EXAM,
                            title = "🎓 يوم امتحان موديول Reproductive — بالتوفيق!",
                            isExamDaySlot = true,
                            orderIndex = 0
                        )
                    ),
                    doneSlots = emptyList()
                )
            )
        }
        return result
    }

    fun getOverdueLectures(
        schedule: List<DaySchedule>,
        lecturesById: Map<String, Lecture>
    ): List<Lecture> {
        val today = DateUtils.todayStr()
        val seen = linkedSetOf<String>()
        val result = mutableListOf<Lecture>()
        for (day in schedule) {
            if (day.date >= today || day.isExamDay) continue
            for (slot in day.allSlots) {
                if (slot.type != SlotType.STUDY) continue
                val id = slot.lectureId ?: continue
                val lec = lecturesById[id] ?: continue
                if (!lec.isDone && seen.add(id)) {
                    result.add(lec)
                }
            }
        }
        return result
    }

    fun getDayStats(day: DaySchedule?, lecturesById: Map<String, Lecture>): DayStats {
        if (day == null) return DayStats(0, 0, 0, 0, 0)
        val all = day.allSlots
        val studySlots = all.filter { it.type == SlotType.STUDY }
        val mins = all.filter { it.type == SlotType.STUDY || it.type == SlotType.REVISION }.sumOf { it.mins }
        val total = studySlots.size
        if (total == 0) return DayStats(0, 0, 0, mins, 0)
        var weightSum = 0.0
        var doneCount = 0
        var doneMins = 0
        for (slot in studySlots) {
            val lec = slot.lectureId?.let { lecturesById[it] } ?: continue
            val w = lec.doneWeight
            weightSum += w
            doneMins += (slot.mins * w).roundToInt()
            if (lec.isDone) doneCount++
        }
        val pct = ((weightSum / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        return DayStats(total = total, done = doneCount, pct = pct, mins = mins, doneMins = doneMins)
    }

    fun findTodayOrNearestIndex(schedule: List<DaySchedule>): Int {
        if (schedule.isEmpty()) return 0
        val today = DateUtils.todayStr()
        val exact = schedule.indexOfFirst { it.date == today }
        if (exact >= 0) return exact
        val next = schedule.indexOfFirst { it.date > today }
        return if (next >= 0) next else schedule.lastIndex
    }
}
