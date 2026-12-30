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

enum class AppThemeStyle(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val descriptionAr: String
) {
    DEFAULT("default", "Default", "الافتراضي (Focus Studio)", "التصميم الأساسي من الموقع بألوان هادئة وواضحة"),
    WIREFRAME("wireframe", "Wireframe", "Wireframe", "خطوط حادة وبساطة هندسية بحدود بارزة"),
    BREEZE("breeze", "Breeze", "Breeze", "سطوح سماوية ناعمة وزوايا مستديرة مريحة"),
    HEARTH("hearth", "Hearth", "Hearth", "درجات دافئة ومريحة للعين في المذاكرة الطويلة"),
    SLATE("slate", "Slate", "Slate", "رمادي أزرق احترافي بتركيز بصري عالٍ"),
    ZEST("zest", "Zest", "Zest", "طابع حيوي منعش وتباين واضح للأزرار"),
    ONYX("onyx", "Onyx", "Onyx", "أسود OLED عميق لتوفير البطارية والتركيز الليلي"),
    MATERIAL_3("material3", "Material Design 3", "Material Design 3", "طبقات M3 حديثة بمساحات وظلال لطيفة");

    companion object {
        fun fromKey(key: String?): AppThemeStyle = entries.find { it.key == key } ?: DEFAULT
    }
}

enum class SoundPack(
    val key: String,
    val labelAr: String,
    val descAr: String
) {
    PLAYFUL("playful", "مرح / بابلز", "خفيف، ممتع ومشجع للمذاكرة"),
    CLASSIC_ACOUSTIC("classic_acoustic", "أكوستيك هادئ (السابق)", "الأصوات الخشبية والزجاجية السابقة"),
    PIANO_MINIMAL("piano_minimal", "بيانو ناعم", "نغمات بيانو دافئة وأنيقة"),
    RETRO_ARCADE("retro_arcade", "أركيد / حماسي", "أصوات ألعاب سريعة وحماسية");

    companion object {
        fun fromKey(key: String?): SoundPack = entries.find { it.key == key } ?: PLAYFUL
    }
}

enum class SoundEffectType(
    val key: String,
    val labelAr: String,
    val descAr: String,
    val previewClip: String
) {
    TAP("tap", "النقر والأزرار", "صوت الضغط على الأزرار والعناصر", "tap"),
    TAB("tab", "تبديل التبويبات", "الانتقال بين الأقسام السفلية", "tab"),
    DAY("day", "تغيير اليوم", "التنقل بين أيام الجدول", "day"),
    SHEET("sheet", "فتح القوائم والنوافذ", "فتح الإعدادات والمشغل والنوافذ", "sheet"),
    SUBTASK("subtask", "إنجاز الخطوات", "مشاهدة / تلخيص / كتاب / أسئلة", "subtask_base"),
    COMPLETE("complete", "إكمال المحاضرة", "احتفالية إنهاء المحاضرة كاملة", "complete"),
    UNDO("undo", "التراجع", "إلغاء تحديد خطوة أو إعادة ضبط", "undo"),
    SAVE("save", "الحفظ", "حفظ الملاحظات والتعديلات والأخطاء", "save"),
    DELETE("delete", "الحذف", "حذف محاضرة أو تقسيم أو خطأ", "delete"),
    STAR("star", "تقييم النجوم", "تقييم مستوى الثقة للمحاضرة", "star_base"),
    MODE("mode", "وضع المذاكرة", "عادي / مضغوط / فائق", "mode"),
    THEME("theme", "المظهر والألوان", "تبديل الوضع الليلي أو لون الثيم", "color"),
    POMO("pomo", "مؤقت البومودورو", "بدء وإيقاف وإعادة ضبط المؤقت", "pomo_start"),
    QUIZ("quiz", "الأسئلة والبطاقات", "إجابة صحيحة أو خاطئة وقلب البطاقة", "quiz_ok"),
    VIDEO("video", "مشغل الفيديو", "التقديم والترجيع وإضافة التقسيمات", "split_add"),
    SPLASH("splash", "صوت البداية", "نغمة تشغيل التطبيق", "splash");

    companion object {
        fun fromKey(key: String?): SoundEffectType? = entries.find { it.key == key }
    }
}

enum class AccentColorOption(
    val key: String,
    val labelAr: String,
    val swatchHex: Long,
    val lightPrimaryHex: Long,
    val darkPrimaryHex: Long
) {
    ORANGE("orange", "برتقالي", 0xFFF97316, 0xFFEA580C, 0xFFFB923C),
    LIME("lime", "أخضر ليموني", 0xFF65A30D, 0xFF4D7C0F, 0xFFA3E635),
    TEAL("teal", "تركواز (الافتراضي)", 0xFF0D9488, 0xFF0F766E, 0xFF34D399),
    BLUE("blue", "أزرق ملكي", 0xFF2563EB, 0xFF1D4ED8, 0xFF60A5FA),
    VIOLET("violet", "بنفسجي مشرق", 0xFF7C3AED, 0xFF6D28D9, 0xFFA78BFA),
    DEEP_PURPLE("deep_purple", "بنفسجي داكن", 0xFF5B21B6, 0xFF5B21B6, 0xFFC084FC),
    PINK("pink", "وردي ماجنتا", 0xFFDB2777, 0xFFBE185D, 0xFFF472B6),
    RED("red", "أحمر مرجاني", 0xFFEF4444, 0xFFDC2626, 0xFFF87171);

    companion object {
        fun fromKey(key: String?): AccentColorOption = entries.find { it.key == key } ?: TEAL
    }
}

enum class PlannerTab(val key: String, val labelAr: String) {
    TASKS("tasks", "اليوم"),
    TIMETABLE("timetable", "الجدول"),
    CALENDAR("calendar", "التقويم"),
    QUESTIONS("questions", "الأسئلة"),
    STATS("stats", "الإحصائيات")
}

enum class TimetableLayout(val key: String, val labelAr: String) {
    TIMELINE("timeline", "خط زمني"),
    GRID("grid", "جدول المديول")
}

enum class CalendarMode(val key: String, val labelAr: String) {
    MONTH("month", "شهر"),
    WEEK("week", "أسبوع")
}

enum class QuestionsMode(val key: String, val labelAr: String) {
    MCQ("mcq", "أسئلة MCQ"),
    FLASHCARD("flashcard", "بطاقات")
}

enum class Subject(val key: String, val label: String, val hex: Long) {
    ANATOMY("Anatomy", "Anatomy", 0xFF0EA5E9),
    PHYSIOLOGY("Physiology", "Physiology", 0xFF8B5CF6),
    HISTOLOGY("Histology", "Histology", 0xFFEC4899),
    PATHOLOGY("Pathology", "Pathology", 0xFFF97316),
    REVISION("Revision", "Revision", 0xFF10B981),
    OTHER("Other", "Other", 0xFF64748B);

    companion object {
        fun fromKey(key: String?): Subject =
            entries.find { it.key.equals(key?.trim(), ignoreCase = true) } ?: OTHER

        val coreSubjects = listOf(PHYSIOLOGY, ANATOMY, PATHOLOGY, HISTOLOGY)
        val questionSubjects = listOf(ANATOMY, PHYSIOLOGY, HISTOLOGY, PATHOLOGY, OTHER)
    }
}

enum class StepKey(
    val key: String,
    val labelAr: String,
    val index: Int,
    val weight: Double,
    val hex: Long
) {
    VIDEO("video", "مشاهدة", 0, 0.45, 0xFF0EA5E9),
    SUMMARY("summary", "تلخيص", 1, 0.25, 0xFF8B5CF6),
    BOOK("book", "الكتاب", 2, 0.20, 0xFFF59E0B),
    MCQ("mcq", "أسئلة", 3, 0.10, 0xFF10B981)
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

enum class VideoSpeed(val value: Double, val label: String) {
    X1(1.0, "1.0x"),
    X1_25(1.25, "1.25x"),
    X1_5(1.5, "1.5x"),
    X2(2.0, "2.0x");

    companion object {
        fun fromValue(v: Double): VideoSpeed =
            entries.minByOrNull { kotlin.math.abs(it.value - v) } ?: X1
    }
}

data class LectureSplit(
    val id: String,
    val label: String,
    val startSec: Int = 0,
    val endSec: Int = 0
)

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
    val orderIndex: Int = 0,
    val note: String = "",
    val confidence: Int = 0,
    val actualMins: Int = 0,
    val videoLastSec: Int = 0,
    val watchedSecs: Int = 0,
    val localVideoUri: String = "",
    val splits: List<LectureSplit> = emptyList(),
    val pomodoroMins: Int = 0,
    val quizSecs: Int = 0
) {
    /**
     * Tailored Pomodoro duration per lecture (in minutes):
     * uses custom value if set, otherwise scales cleanly with the lecture's normal hours.
     */
    val effectivePomodoroMins: Int
        get() = if (pomodoroMins > 0) {
            pomodoroMins.coerceIn(5, 180)
        } else {
            when {
                normalHours <= 3.0 -> 25
                normalHours <= 4.0 -> 30
                normalHours <= 4.5 -> 40
                normalHours <= 5.0 -> 45
                normalHours <= 5.5 -> 50
                else -> 60
            }
        }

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

    /** Weighted progress 0.0..1.0 matching Focus Studio (45/25/20/10%). */
    val doneWeight: Double
        get() = (if (videoDone) StepKey.VIDEO.weight else 0.0) +
            (if (summaryDone) StepKey.SUMMARY.weight else 0.0) +
            (if (bookDone) StepKey.BOOK.weight else 0.0) +
            (if (mcqDone) StepKey.MCQ.weight else 0.0)

    val isDone: Boolean get() = doneStepsCount == 4
    val isOrphan: Boolean get() = doneStepsCount == 3
    val remainingStep: StepKey?
        get() = if (doneStepsCount == 3) StepKey.entries.firstOrNull { !isStepDone(it) } else null

    val progressPct: Int get() = Math.round(doneWeight * 100.0).toInt().coerceIn(0, 100)
}

data class QuestionItem(
    val id: Int,
    val stem: String,
    val options: List<String>,
    val answer: String?,
    val answerConfidence: Double?,
    val answerSource: String?,
    val subject: Subject,
    val lectureId: String?,
    val occurrences: Int
)

data class MistakeItem(
    val id: String,
    val subject: Subject,
    val lectureId: String? = null,
    val source: String = "MCQ",
    val reason: String = "نسيان",
    val text: String,
    val resolved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class FlashcardEntry(
    val id: String,
    val subject: Subject,
    val badge: String,
    val front: String,
    val back: String,
    val lectureId: String? = null,
    val mistakeId: String? = null
)

data class RequirementItem(
    val id: String,
    val title: String,
    val desc: String,
    val status: String
)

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
    val isDarkMode: Boolean = true,
    val themeStyle: AppThemeStyle = AppThemeStyle.DEFAULT,
    val accentColor: AccentColorOption = AccentColorOption.TEAL,
    val videoSpeed: Double = 1.0,
    val kpiVisible: Boolean = true,
    val reqChecksCsv: String = "r1",
    val startDate: String = "2026-12-19",
    val examDate: String = "2027-01-03",
    val normalStart: String = "11:00",
    val normalEnd: String = "21:00",
    val soundMuted: Boolean = false,
    val soundPack: SoundPack = SoundPack.PLAYFUL,
    val mutedEffectsCsv: String = "",
    val effectPacksJson: String = "{}",
    val subjectQuizSecsJson: String = "{}",
    val notificationsEnabled: Boolean = true,
    val leadTimeMinutes: Int = 10,
    val alsoAlertAtStart: Boolean = false,
    val morningSummaryEnabled: Boolean = true,
    val morningSummaryHour: Int = 8,
    val morningSummaryMinute: Int = 0
) {
    val reqChecks: Set<String>
        get() = reqChecksCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()

    val mutedEffectsSet: Set<String>
        get() = mutedEffectsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()

    val effectPacksMap: Map<String, SoundPack>
        get() = runCatching {
            val obj = org.json.JSONObject(effectPacksJson.ifBlank { "{}" })
            val out = mutableMapOf<String, SoundPack>()
            val it = obj.keys()
            while (it.hasNext()) {
                val k = it.next()
                val v = obj.optString(k)
                if (v.isNotBlank()) out[k] = SoundPack.fromKey(v)
            }
            out.toMap()
        }.getOrDefault(emptyMap())

    val subjectQuizSecsMap: Map<String, Int>
        get() = runCatching {
            val obj = org.json.JSONObject(subjectQuizSecsJson.ifBlank { "{}" })
            val out = mutableMapOf<String, Int>()
            val it = obj.keys()
            while (it.hasNext()) {
                val k = it.next()
                val v = obj.optInt(k, 0)
                if (v > 0) out[k] = v
            }
            out.toMap()
        }.getOrDefault(emptyMap())
}

data class InfoDialogContent(
    val title: String,
    val body: String
)

object DefaultCatalog {
    val EXTRA_LINKS_BY_ID: Map<String, List<String>> = mapOf(
        "ana-1" to listOf("https://youtu.be/936-1zX_w48"),
        "his-1" to listOf("https://youtu.be/q1-gU4uN0zE"),
        "ana-2" to listOf("https://youtu.be/Yy3SBBZRo7w", "https://youtu.be/ox2cx_JGa_A"),
        "his-2" to listOf("https://youtu.be/BHep4Gas6_c", "https://youtu.be/ohJ7zImbzAA"),
        "his-3" to listOf("https://youtu.be/U--58byw4AA"),
        "ana-3" to listOf("https://youtu.be/bcWutDBY-EY")
    )

    val LECTURES: List<LectureSeed> = listOf(
        LectureSeed("ana-1", Subject.ANATOMY, "Bony pelvis and Joints & ligaments", 5.0, 5.0, 4.0, "Ana ص 1–30", "https://youtu.be/HEENagk21v0", EXTRA_LINKS_BY_ID["ana-1"].orEmpty()),
        LectureSeed("his-1", Subject.HISTOLOGY, "Ovary", 4.0, 4.0, 3.0, "Histo ص 86–93", "https://youtu.be/YARnG6Z6u-E", EXTRA_LINKS_BY_ID["his-1"].orEmpty()),
        LectureSeed("phy-1", Subject.PHYSIOLOGY, "Oogenesis + ovarian cycle", 4.5, 4.5, 3.0, "Phy ص 2–10", "https://www.youtube.com/watch?v=LHEwaWbaBKM&t=42"),
        LectureSeed("phy-2", Subject.PHYSIOLOGY, "Regulation of ovarian cycle + ovarian hormones (estrogen & progesterone)", 5.5, 5.5, 4.0, "Phy ص 10–19", "https://www.youtube.com/watch?v=-z_xvgElNZE"),
        LectureSeed("ana-2", Subject.ANATOMY, "Muscles, nerves and vessels of pelvis", 5.5, 5.5, 4.0, "Ana ص 31–55", "https://youtu.be/HEENagk21v0", EXTRA_LINKS_BY_ID["ana-2"].orEmpty()),
        LectureSeed("his-2", Subject.HISTOLOGY, "Fallopian tube & Uterus (menstrual cycle)", 4.0, 4.0, 3.0, "Histo ص 94–100", "https://youtu.be/VqFfv8xgvyg", EXTRA_LINKS_BY_ID["his-2"].orEmpty()),
        LectureSeed("pat-1", Subject.PATHOLOGY, "Vulval, vaginal & placental patho", 4.5, 4.5, 3.0, "Path ص 2–18", "https://www.youtube.com/watch?v=vf6sQCBkRew&t=1605"),
        LectureSeed("his-3", Subject.HISTOLOGY, "Vagina & placenta", 3.5, 3.5, 2.5, "Histo ص 101–105", "https://youtu.be/qyw-4803e3Y", EXTRA_LINKS_BY_ID["his-3"].orEmpty()),
        LectureSeed("phy-3", Subject.PHYSIOLOGY, "Menstrual cycle & Abnormalities of ovarian function", 4.5, 4.5, 3.0, "Phy ص 20–26", "https://www.youtube.com/watch?v=LHEwaWbaBKM&t=945"),
        LectureSeed("ana-3", Subject.ANATOMY, "Pelvic fascia and peritoneum, Introduction to the anatomy of the female genital system. Anatomy of the ovary and uterine tube", 4.0, 4.0, 2.5, "Ana ص 56–63, 83–91", "https://youtu.be/H8BcUP9xU6o", EXTRA_LINKS_BY_ID["ana-3"].orEmpty()),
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

    val SEED_MISTAKES: List<MistakeItem> = listOf(
        MistakeItem(
            id = "m-1",
            subject = Subject.ANATOMY,
            lectureId = "ana-2",
            source = "MCQ",
            reason = "لخبطة بين اختيارين",
            text = "Pudendal nerve exits via greater sciatic foramen & re-enters via lesser sciatic foramen",
            resolved = false
        ),
        MistakeItem(
            id = "m-2",
            subject = Subject.PHYSIOLOGY,
            lectureId = "phy-2",
            source = "Flashcard",
            reason = "نسيان",
            text = "LH surge precedes ovulation by 24–36 hours (peak estrogen positive feedback)",
            resolved = false
        )
    )

    val MISTAKE_REASONS: List<String> = listOf(
        "نسيان",
        "لخبطة بين اختيارين",
        "فهم خاطئ",
        "قراءة سريعة للسؤال",
        "معلومة جديدة"
    )

    val REQUIREMENTS: List<RequirementItem> = listOf(
        RequirementItem("r1", "بيانات المحاضرات والروابط الأساسية", "قائمة الـ 18 محاضرة المدمجة داخل التطبيق، عدد الساعات، الصفحات، وروابط الفيديو الحالية.", "جاهز"),
        RequirementItem("r2", "تأكيد تواريخ الموديول والجدول الفعلي", "مراجعة تاريخ البداية وتاريخ الامتحان وساعات المذاكرة المتاحة يومياً من الإعدادات.", "مطلوب مراجعته"),
        RequirementItem("r3", "بنك الأسئلة الكامل (954 سؤالاً)", "تم تضمين ملف الأسئلة الكامل أوفلاين داخل التطبيق مع الفلترة بالمادة والمحاضرة واليوم.", "جاهز"),
        RequirementItem("r4", "التخزين المحلي والإشعارات المخصصة", "حفظ محلي بالكامل بدون تسجيل دخول، مع إشعارات مخصصة قبل بداية كل محاضرة ومراجعة بـ 10 دقائق.", "جاهز")
    )

    val INFO_TEXTS: Map<String, InfoDialogContent> = mapOf(
        "kpi-margin" to InfoDialogContent(
            "الهامش الآمن",
            "يقارن الساعات المتبقية عليك بعدد الأيام المتبقية للامتحان. لو في عجز ساعات، ينبهك فوراً لتتحول للوضع المضغوط أو الفائق."
        ),
        "kpi-orphan" to InfoDialogContent(
            "الخطوة اليتيمة",
            "يجمع المحاضرات التي أنجزت فيها 3 خطوات من 4 وتبقى لها خطوة واحدة فقط، لتقفلها بسرعة وترفع نسبة إنجازك."
        ),
        "focus-pomo" to InfoDialogContent(
            "استوديو التركيز (بومودورو)",
            "مؤقت تركيز متصل للمحاضرة المختارة؛ تقدر تسيبه عائم على الشاشة أثناء التصفح، ويحفظ دقائق مذاكرتك الفعلية داخل سجل المحاضرة تلقائياً."
        ),
        "cal-modes" to InfoDialogContent(
            "أوضاع المراجعة",
            "الشهر يعرض خريطة المديول كاملة بحلقات تقدم لكل مادة داخل كل يوم؛ والأسبوع يعرض الـ 7 أيام بالتفصيل لتراجع خطتك بسرعة."
        ),
        "cal-spaced" to InfoDialogContent(
            "التكرار المتباعد والخطوة اليتيمة",
            "المحاضرات ذات الثقة الضعيفة (1–3 نجوم) تدخل قائمة التكرار المتباعد لتراجعها قبل الامتحان، وتظهر معها المحاضرات المتبقي لها خطوة واحدة فقط."
        ),
        "stats-chart" to InfoDialogContent(
            "الرسم البياني للساعات",
            "يعرض نسبة الإنجاز الإجمالية للمديول ومنحنى الساعات التراكمي المخطط مقابل الفعلي مع إمكانية التبديل بين الأعمدة والمنحنيات."
        ),
        "mode-switch" to InfoDialogContent(
            "أوضاع المذاكرة الثلاثة",
            "الوضع العادي يوزع المهام على كامل ساعاتك اليومية بدون ضغط، المضغوط يقلّص الوقت لنسبة 80% عند ضيق الوقت، والفائق يختصر لأولويات الامتحان الحرجة بنسبة 65% مع إعادة بناء الجدول فوراً."
        ),
        "stats-mistakes" to InfoDialogContent(
            "دفتر الأخطاء والمصائد",
            "سجّل الأسئلة التي أخطأت فيها وسبب الخطأ لتظهر لك تلقائياً في بطاقات الاسترجاع السريع وفي إحصائيات الأخطاء."
        )
    )
}
