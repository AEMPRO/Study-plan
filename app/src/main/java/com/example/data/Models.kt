package com.example.data

enum class StudyMode(
    val key: String,
    val labelAr: String,
    val subtitleAr: String,
    val defaultStartMin: Int,
    val defaultEndMin: Int,
    val breakMins: Int,
    val compressRatio: Double
) {
    NORMAL(
        key = "normal",
        labelAr = "عادي",
        subtitleAr = "الوضع العادي — وتيرة مريحة ومتوازنة",
        defaultStartMin = 11 * 60,
        defaultEndMin = 21 * 60,
        breakMins = 60,
        compressRatio = 0.0
    ),
    COMPRESSED(
        key = "compressed",
        labelAr = "مضغوط",
        subtitleAr = "الوضع المضغوط — تركيز أعلى واستراحات أقصر",
        defaultStartMin = 10 * 60,
        defaultEndMin = 23 * 60,
        breakMins = 30,
        compressRatio = 0.35
    ),
    ULTRA(
        key = "ultra",
        labelAr = "فائق",
        subtitleAr = "الوضع الفائق — أقصى سرعة قبل الامتحان",
        defaultStartMin = 9 * 60,
        defaultEndMin = 25 * 60,
        breakMins = 30,
        compressRatio = 0.85
    );

    companion object {
        fun fromKey(key: String?): StudyMode = entries.find { it.key == key } ?: NORMAL
    }
}

enum class PlannerTab(val key: String, val labelAr: String) {
    TASKS("tasks", "مهام اليوم"),
    TIMETABLE("timetable", "Timetable"),
    CALENDAR("calendar", "Calendar"),
    STATS("stats", "الإحصائيات")
}

enum class TimetableLayout(val key: String, val labelAr: String) {
    VERTICAL("vertical", "رأسي"),
    HORIZONTAL("horizontal", "أفقي")
}

enum class CalendarMode(val key: String, val labelAr: String) {
    MONTH("month", "شهر"),
    WEEK("week", "أسبوع"),
    CARDS("cards", "بطاقات")
}

enum class Subject(val key: String, val label: String) {
    ANATOMY("Anatomy", "Anatomy"),
    PHYSIOLOGY("Physiology", "Physiology"),
    HISTOLOGY("Histology", "Histology"),
    PATHOLOGY("Pathology", "Pathology"),
    REVISION("Revision", "Revision");

    companion object {
        fun fromKey(key: String): Subject = entries.find { it.key.equals(key, ignoreCase = true) } ?: ANATOMY
        val coreSubjects = listOf(PHYSIOLOGY, ANATOMY, PATHOLOGY, HISTOLOGY)
    }
}

enum class StepKey(val key: String, val labelAr: String, val index: Int) {
    VIDEO("video", "مشاهدة", 0),
    SUMMARY("summary", "تلخيص", 1),
    BOOK("book", "الكتاب", 2),
    MCQ("mcq", "أسئلة", 3)
}

enum class SlotType(val key: String) {
    STUDY("study"),
    REVISION("revision"),
    BREAK("break"),
    EXAM("exam");

    companion object {
        fun fromKey(key: String): SlotType = entries.find { it.key == key } ?: STUDY
    }
}

data class LectureSeed(
    val id: String,
    val subject: Subject,
    val title: String,
    val hours: Double,
    val normalHours: Double,
    val minHours: Double,
    val pagesRef: String,
    val link: String,
    val extraLinks: List<String> = emptyList()
)

data class Lecture(
    val id: String,
    val subject: Subject,
    val title: String,
    val hours: Double,
    val normalHours: Double,
    val minHours: Double,
    val pagesRef: String,
    val link: String,
    val extraLinks: List<String>,
    val videoDone: Boolean = false,
    val summaryDone: Boolean = false,
    val bookDone: Boolean = false,
    val mcqDone: Boolean = false,
    val orderIndex: Int = 0
) {
    fun isStepDone(step: StepKey): Boolean = when (step) {
        StepKey.VIDEO -> videoDone
        StepKey.SUMMARY -> summaryDone
        StepKey.BOOK -> bookDone
        StepKey.MCQ -> mcqDone
    }

    fun withStep(step: StepKey, value: Boolean): Lecture = when (step) {
        StepKey.VIDEO -> copy(videoDone = value)
        StepKey.SUMMARY -> copy(summaryDone = value)
        StepKey.BOOK -> copy(bookDone = value)
        StepKey.MCQ -> copy(mcqDone = value)
    }

    val doneStepsCount: Int
        get() = (if (videoDone) 1 else 0) +
            (if (summaryDone) 1 else 0) +
            (if (bookDone) 1 else 0) +
            (if (mcqDone) 1 else 0)

    val isDone: Boolean get() = doneStepsCount == 4
    val progressPct: Int get() = Math.round((doneStepsCount / 4f) * 100f)
}

data class ScheduleSlot(
    val id: Long = 0L,
    val date: String,
    val type: SlotType,
    val lectureId: String? = null,
    val subject: Subject? = null,
    val title: String = "",
    val startMin: Int? = null,
    val endMin: Int? = null,
    val mins: Int = 0,
    val isArchivedDone: Boolean = false,
    val isExamDaySlot: Boolean = false,
    val orderIndex: Int = 0
)

data class DaySchedule(
    val date: String,
    val isExamDay: Boolean,
    val slots: List<ScheduleSlot>,
    val doneSlots: List<ScheduleSlot>
) {
    val allSlots: List<ScheduleSlot> get() = slots + doneSlots
}

data class DayStats(
    val total: Int,
    val done: Int,
    val pct: Int,
    val mins: Int,
    val doneMins: Int
)

data class PlannerSettings(
    val mode: StudyMode = StudyMode.NORMAL,
    val startDate: String = "2026-12-19",
    val examDate: String = "2027-01-03",
    val normalStart: String = "11:00",
    val normalEnd: String = "21:00",
    val soundMuted: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val leadTimeMinutes: Int = 10,
    val alsoAlertAtStart: Boolean = false,
    val morningSummaryEnabled: Boolean = true,
    val morningSummaryHour: Int = 8,
    val morningSummaryMinute: Int = 0
)

object DefaultCatalog {
    val LECTURES: List<LectureSeed> = listOf(
        LectureSeed("ana-1", Subject.ANATOMY, "Bony pelvis and Joints & ligaments", 5.0, 5.0, 4.0, "Ana ص 1–30", "https://youtu.be/HEENagk21v0"),
        LectureSeed("his-1", Subject.HISTOLOGY, "Ovary", 4.0, 4.0, 3.0, "Histo ص 86–93", "https://youtu.be/YARnG6Z6u-E"),
        LectureSeed("phy-1", Subject.PHYSIOLOGY, "Oogenesis + ovarian cycle", 4.5, 4.5, 3.0, "Phy ص 2–10", "https://www.youtube.com/watch?v=LHEwaWbaBKM&t=42"),
        LectureSeed("phy-2", Subject.PHYSIOLOGY, "Regulation of ovarian cycle + ovarian hormones (estrogen & progesterone)", 5.5, 5.5, 4.0, "Phy ص 10–19", "https://www.youtube.com/watch?v=-z_xvgElNZE"),
        LectureSeed("ana-2", Subject.ANATOMY, "Muscles, nerves and vessels of pelvis", 5.5, 5.5, 4.0, "Ana ص 31–55", "https://youtu.be/HEENagk21v0", listOf("https://youtu.be/Yy3SBBZRo7w", "https://youtu.be/ox2cx_JGa_A")),
        LectureSeed("his-2", Subject.HISTOLOGY, "Fallopian tube & Uterus (menstrual cycle)", 4.0, 4.0, 3.0, "Histo ص 94–100", "https://youtu.be/VqFfv8xgvyg", listOf("https://youtu.be/BHep4Gas6_c", "https://youtu.be/ohJ7zImbzAA")),
        LectureSeed("pat-1", Subject.PATHOLOGY, "Vulval, vaginal & placental patho", 4.5, 4.5, 3.0, "Path ص 2–18", "https://www.youtube.com/watch?v=vf6sQCBkRew&t=1605"),
        LectureSeed("his-3", Subject.HISTOLOGY, "Vagina & placenta", 3.5, 3.5, 2.5, "Histo ص 101–105", "https://youtu.be/qyw-4803e3Y", listOf("https://youtu.be/U--58byw4AA")),
        LectureSeed("phy-3", Subject.PHYSIOLOGY, "Menstrual cycle & Abnormalities of ovarian function", 4.5, 4.5, 3.0, "Phy ص 20–26", "https://www.youtube.com/watch?v=LHEwaWbaBKM&t=945"),
        LectureSeed("ana-3", Subject.ANATOMY, "Pelvic fascia and peritoneum, Introduction to the anatomy of the female genital system. Anatomy of the ovary and uterine tube", 4.0, 4.0, 2.5, "Ana ص 56–63, 83–91", "https://youtu.be/H8BcUP9xU6o", listOf("https://youtu.be/bcWutDBY-EY")),
        LectureSeed("phy-4", Subject.PHYSIOLOGY, "Pregnancy (fertilization & implantation) & Placenta", 4.5, 4.5, 3.0, "Phy ص 27–33", "https://www.youtube.com/watch?v=zwC32rjFgow&t=203"),
        LectureSeed("pat-2", Subject.PATHOLOGY, "Uterine diseases and tumors", 5.5, 5.5, 4.0, "Path ص 18–32", "https://www.youtube.com/watch?v=vmI-JHHrwhM&t=1301"),
        LectureSeed("ana-4", Subject.ANATOMY, "Uterus and vagina", 4.5, 4.5, 3.5, "Ana ص 64–82, 92–95", "https://youtu.be/f3vu7ahB3fk"),
        LectureSeed("his-4", Subject.HISTOLOGY, "Mammary gland", 3.0, 3.0, 2.0, "Histo ص 106–108", "https://youtu.be/WphCnLi8kdk"),
        LectureSeed("pat-3", Subject.PATHOLOGY, "Ovarian pathology", 6.0, 6.0, 5.0, "Path ص 33–57", "https://www.youtube.com/watch?v=JSQaVWzewIM&t=311"),
        LectureSeed("ana-5", Subject.ANATOMY, "Development of female genital system", 4.0, 4.0, 2.5, "Ana ص 96–107", "https://youtu.be/D_3FB-QWKQU"),
        LectureSeed("pat-4", Subject.PATHOLOGY, "Trophoblastic diseases", 4.0, 4.0, 2.5, "Path ص 57–66", "https://www.youtube.com/watch?v=JSQaVWzewIM"),
        LectureSeed("phy-5", Subject.PHYSIOLOGY, "Labor + Lactation & Fetal & neonatal physiology", 5.0, 5.0, 4.0, "Phy ص 34–40", "https://www.youtube.com/watch?v=zwC32rjFgow&t=7200")
    )

    val REVISION_TASKS: List<LectureSeed> = listOf(
        LectureSeed("rev-1", Subject.REVISION, "مراجعة شاملة Anatomy + حل امتحانات سابقة", 4.0, 4.0, 4.0, "", ""),
        LectureSeed("rev-2", Subject.REVISION, "مراجعة شاملة Physiology + حل امتحانات سابقة", 4.0, 4.0, 4.0, "", ""),
        LectureSeed("rev-3", Subject.REVISION, "مراجعة شاملة Histology + Pathology", 4.5, 4.5, 4.5, "", ""),
        LectureSeed("rev-4", Subject.REVISION, "مراجعة ليلة الامتحان (أهم النقاط وملخصاتك)", 5.0, 5.0, 5.0, "", "")
    )
}
