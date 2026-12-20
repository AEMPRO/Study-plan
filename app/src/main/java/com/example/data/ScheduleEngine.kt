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

    fun effectiveHoursFor(lecture: Lecture, compressRatio: Double): Double {
        val base = if (lecture.normalHours > 0) lecture.normalHours else lecture.hours
        val floor = if (lecture.minHours > 0) lecture.minHours else max(1.5, ((base * 0.72) * 10).roundToInt() / 10.0)
        val scaled = (base - (base - floor) * compressRatio) * ((4 - lecture.doneStepsCount) / 4.0)
        return max(0.0, (scaled * 100.0).roundToInt() / 100.0)
    }

    fun remainingHoursFor(lecture: Lecture): Double {
        val rem = lecture.hours * ((4 - lecture.doneStepsCount) / 4.0)
        return max(0.0, (rem * 100.0).roundToInt() / 100.0)
    }

    fun buildSchedule(
        lectures: List<Lecture>,
        settings: PlannerSettings,
        previousSchedule: List<DaySchedule> = emptyList()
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
        // Handle end times crossing midnight cleanly (e.g. 23:00 -> 01:00)
        val endM = if (rawEndM <= startM) rawEndM + 1440 else rawEndM

        val dates = DateUtils.dateRange(settings.startDate, settings.examDate)
        val studyDates = if (dates.size > 1) dates.dropLast(1) else dates

        val pendingItems = lectures
            .filter { !it.isDone }
            .mapNotNull { lec ->
                val eff = effectiveHoursFor(lec, mode.compressRatio)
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
                    remMins = (eff * 60.0).roundToInt()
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

        // Preserve completed lecture slots on their original dates just like the HTML planner.
        val lecById = lectures.associateBy { it.id }
        val keptIds = mutableSetOf<String>()
        previousSchedule.forEach { day ->
            day.allSlots.forEach { sl ->
                val lecId = sl.lectureId ?: return@forEach
                val lec = lecById[lecId] ?: return@forEach
                if (lec.isDone && sl.type == SlotType.STUDY) {
                    val targetDate = if (daysDoneSlots.containsKey(day.date)) day.date else studyDates.firstOrNull()
                    if (targetDate != null && keptIds.add("$lecId@$targetDate")) {
                        keptIds.add(lecId)
                        val list = daysDoneSlots[targetDate]!!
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
            val list = daysDoneSlots[firstDate]!!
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

        val result = studyDates.map { date ->
            DaySchedule(
                date = date,
                isExamDay = false,
                slots = daysSlots[date].orEmpty(),
                doneSlots = daysDoneSlots[date].orEmpty()
            )
        }.toMutableList()

        if (dates.size > 1) {
            val examDate = dates.last()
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

    fun getDayStats(day: DaySchedule?, lecturesById: Map<String, Lecture>): DayStats {
        if (day == null) return DayStats(0, 0, 0, 0, 0)
        val all = day.allSlots
        val studySlots = all.filter { it.type == SlotType.STUDY }
        val mins = all.filter { it.type == SlotType.STUDY || it.type == SlotType.REVISION }.sumOf { it.mins }
        val total = studySlots.size
        if (total == 0) return DayStats(0, 0, 0, mins, 0)
        var stepsSum = 0
        var doneCount = 0
        var doneMins = 0
        for (slot in studySlots) {
            val lec = slot.lectureId?.let { lecturesById[it] } ?: continue
            val dc = lec.doneStepsCount
            stepsSum += dc
            doneMins += ((slot.mins * (dc / 4.0))).roundToInt()
            if (lec.isDone) doneCount++
        }
        val pct = ((stepsSum / (total * 4.0)) * 100.0).roundToInt()
        return DayStats(total = total, done = doneCount, pct = pct, mins = mins, doneMins = doneMins)
    }

    fun findTodayOrNearestIndex(schedule: List<DaySchedule>): Int {
        if (schedule.isEmpty()) return 0
        val today = DateUtils.todayStr()
        val exact = schedule.indexOfFirst { it.date == today }
        if (exact >= 0) return exact
        return 0
    }
}
