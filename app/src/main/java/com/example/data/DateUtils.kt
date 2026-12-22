package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object DateUtils {
    private val isoFormatLocal = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    private val arabicLocale = Locale("ar", "EG")

    private val arabicDayNames = arrayOf(
        "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    private val arabicMonthNames = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val dayArCache = ConcurrentHashMap<String, String>()
    private val satOffsetCache = ConcurrentHashMap<String, Int>()

    fun pad2(n: Int): String = n.toString().padStart(2, '0')

    fun todayStr(): String = formatCalendar(Calendar.getInstance())

    fun formatCalendar(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "$y-${pad2(m)}-${pad2(d)}"
    }

    fun parseDate(dateStr: String): Calendar {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return try {
            val parts = dateStr.trim().split("-")
            if (parts.size == 3) {
                cal.set(Calendar.YEAR, parts[0].toInt())
                cal.set(Calendar.MONTH, parts[1].toInt() - 1)
                cal.set(Calendar.DAY_OF_MONTH, parts[2].toInt())
            } else {
                isoFormatLocal.get()?.parse(dateStr)?.let { cal.time = it }
            }
            cal
        } catch (_: Exception) {
            cal
        }
    }

    fun dateRange(start: String, end: String): List<String> {
        val out = mutableListOf<String>()
        val cur = parseDate(start)
        val endCal = parseDate(end)
        var guard = 0
        while (!cur.after(endCal) && guard < 180) {
            out.add(formatCalendar(cur))
            cur.add(Calendar.DAY_OF_MONTH, 1)
            guard++
        }
        return out.ifEmpty { listOf(start) }
    }

    fun dayOfMonthNumber(dateStr: String): Int =
        dateStr.split("-").getOrNull(2)?.toIntOrNull() ?: 1

    fun monthDayShort(dateStr: String): String {
        val parts = dateStr.split("-")
        return if (parts.size == 3) "${parts[1]}-${parts[2]}" else dateStr
    }

    /** Matches JS `(first.getDay() + 1) % 7` where Saturday is column 0. */
    fun saturdayBasedOffset(dateStr: String): Int {
        if (satOffsetCache.size > 400) satOffsetCache.clear()
        return satOffsetCache.getOrPut(dateStr) {
            val cal = parseDate(dateStr)
            // Calendar.DAY_OF_WEEK: SUNDAY=1..SATURDAY=7 -> JS getDay(): 0=SUN..6=SAT
            val jsDay = cal.get(Calendar.DAY_OF_WEEK) - 1
            (jsDay + 1) % 7
        }
    }

    fun formatDayAr(dateStr: String): String {
        if (dayArCache.size > 400) dayArCache.clear()
        return dayArCache.getOrPut(dateStr) {
            val cal = parseDate(dateStr)
            val dow = arabicDayNames[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val month = arabicMonthNames[cal.get(Calendar.MONTH).coerceIn(0, 11)]
            "$dow، $day $month"
        }
    }

    fun parseHHMM(hhmm: String, fallbackMin: Int = 11 * 60): Int {
        val parts = hhmm.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return fallbackMin
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        if (h !in 0..29 || m !in 0..59) return fallbackMin
        return h * 60 + m
    }

    fun fmtHHMM24(hour: Int, minute: Int): String = "${pad2(hour)}:${pad2(minute)}"

    fun fmtMin(totalMin: Int): String {
        val norm = ((totalMin % 1440) + 1440) % 1440
        val h = norm / 60
        val m = norm % 60
        val h12 = if (h % 12 == 0) 12 else h % 12
        val suffix = if (h >= 12) "م" else "ص"
        return "$h12:${pad2(m)} $suffix"
    }

    fun fmtDuration(mins: Int): String {
        val h = mins / 60
        val m = mins % 60
        return when {
            h > 0 && m > 0 -> "${h}س ${m}د"
            h > 0 -> "${h}س"
            else -> "${m}د"
        }
    }

    fun epochMillisFor(dateStr: String, minuteOfDay: Int): Long {
        val cal = parseDate(dateStr)
        val dayOffset = if (minuteOfDay >= 0) minuteOfDay / 1440 else ((minuteOfDay - 1439) / 1440)
        val minInDay = ((minuteOfDay % 1440) + 1440) % 1440
        cal.add(Calendar.DAY_OF_MONTH, dayOffset)
        cal.set(Calendar.HOUR_OF_DAY, minInDay / 60)
        cal.set(Calendar.MINUTE, minInDay % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun arabicLocaleRef(): Locale = arabicLocale
}
