package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "lectures")
data class LectureEntity(
    @PrimaryKey val id: String,
    val subjectKey: String,
    val title: String,
    val hours: Double,
    val normalHours: Double,
    val minHours: Double,
    val pagesRef: String,
    val link: String,
    val extraLinksJoined: String,
    val videoDone: Boolean,
    val summaryDone: Boolean,
    val bookDone: Boolean,
    val mcqDone: Boolean,
    val orderIndex: Int,
    val note: String = "",
    val confidence: Int = 0,
    val actualMins: Int = 0,
    val videoLastSec: Int = 0,
    val watchedSecs: Int = 0,
    val localVideoUri: String = "",
    val splitsJson: String = "[]",
    val pomodoroMins: Int = 0,
    val quizSecs: Int = 0
)

@Entity(tableName = "schedule_slots")
data class ScheduleSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String,
    val typeKey: String,
    val lectureId: String?,
    val subjectKey: String?,
    val title: String,
    val startMin: Int?,
    val endMin: Int?,
    val mins: Int,
    val isArchivedDone: Boolean,
    val isExamDaySlot: Boolean,
    val orderIndex: Int
)

@Entity(tableName = "mistakes")
data class MistakeEntity(
    @PrimaryKey val id: String,
    val subjectKey: String,
    val lectureId: String?,
    val source: String,
    val reason: String,
    val text: String,
    val resolved: Boolean,
    val createdAt: Long
)

@Dao
interface PlannerDao {
    @Query("SELECT * FROM lectures ORDER BY orderIndex ASC")
    fun observeLectures(): Flow<List<LectureEntity>>

    @Query("SELECT * FROM lectures ORDER BY orderIndex ASC")
    suspend fun getLecturesSnapshot(): List<LectureEntity>

    @Query("SELECT * FROM lectures WHERE id = :id LIMIT 1")
    suspend fun getLectureById(id: String): LectureEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLectures(items: List<LectureEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLecture(item: LectureEntity)

    @Query("DELETE FROM lectures WHERE id = :id")
    suspend fun deleteLectureById(id: String)

    @Query("DELETE FROM lectures")
    suspend fun clearLectures()

    @Query("SELECT * FROM schedule_slots ORDER BY date ASC, isArchivedDone ASC, orderIndex ASC")
    fun observeScheduleSlots(): Flow<List<ScheduleSlotEntity>>

    @Query("SELECT * FROM schedule_slots ORDER BY date ASC, isArchivedDone ASC, orderIndex ASC")
    suspend fun getScheduleSlotsSnapshot(): List<ScheduleSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduleSlots(slots: List<ScheduleSlotEntity>)

    @Query("DELETE FROM schedule_slots")
    suspend fun clearScheduleSlots()

    @Query("SELECT * FROM mistakes ORDER BY resolved ASC, createdAt DESC")
    fun observeMistakes(): Flow<List<MistakeEntity>>

    @Query("SELECT * FROM mistakes ORDER BY resolved ASC, createdAt DESC")
    suspend fun getMistakesSnapshot(): List<MistakeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMistake(item: MistakeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMistakes(items: List<MistakeEntity>)

    @Query("DELETE FROM mistakes WHERE id = :id")
    suspend fun deleteMistakeById(id: String)

    @Query("DELETE FROM mistakes")
    suspend fun clearMistakes()

    @Transaction
    suspend fun replaceSchedule(slots: List<ScheduleSlotEntity>) {
        clearScheduleSlots()
        if (slots.isNotEmpty()) {
            insertScheduleSlots(slots)
        }
    }

    @Transaction
    suspend fun resetAll(
        lectures: List<LectureEntity>,
        slots: List<ScheduleSlotEntity>,
        mistakes: List<MistakeEntity>
    ) {
        clearLectures()
        clearScheduleSlots()
        clearMistakes()
        upsertLectures(lectures)
        if (slots.isNotEmpty()) insertScheduleSlots(slots)
        if (mistakes.isNotEmpty()) upsertMistakes(mistakes)
    }
}

@Database(
    entities = [LectureEntity::class, ScheduleSlotEntity::class, MistakeEntity::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun plannerDao(): PlannerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE lectures ADD COLUMN pomodoroMins INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE lectures ADD COLUMN quizSecs INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "repro_planner_db"
                )
                    .addMigrations(MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

private const val LINK_SEPARATOR = "|||"

private fun encodeSplits(splits: List<LectureSplit>): String {
    val arr = JSONArray()
    splits.forEach { sp ->
        arr.put(
            JSONObject().apply {
                put("id", sp.id)
                put("label", sp.label)
                put("startSec", sp.startSec)
                put("endSec", sp.endSec)
            }
        )
    }
    return arr.toString()
}

private fun decodeSplits(raw: String): List<LectureSplit> {
    if (raw.isBlank() || raw == "[]") return emptyList()
    return try {
        val arr = JSONArray(raw)
        val out = mutableListOf<LectureSplit>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            out.add(
                LectureSplit(
                    id = obj.optString("id", "sp-$i"),
                    label = obj.optString("label", "جزء ${i + 1}"),
                    startSec = obj.optInt("startSec", 0),
                    endSec = obj.optInt("endSec", 0)
                )
            )
        }
        out
    } catch (_: Exception) {
        emptyList()
    }
}

fun LectureEntity.toDomain(): Lecture = Lecture(
    id = id,
    subject = Subject.fromKey(subjectKey),
    title = title,
    hours = hours,
    normalHours = normalHours,
    minHours = minHours,
    pagesRef = pagesRef,
    link = link,
    extraLinks = if (extraLinksJoined.isBlank()) emptyList() else extraLinksJoined.split(LINK_SEPARATOR),
    videoDone = videoDone,
    summaryDone = summaryDone,
    bookDone = bookDone,
    mcqDone = mcqDone,
    orderIndex = orderIndex,
    note = note,
    confidence = confidence,
    actualMins = actualMins,
    videoLastSec = videoLastSec,
    watchedSecs = watchedSecs,
    localVideoUri = localVideoUri,
    splits = decodeSplits(splitsJson),
    pomodoroMins = pomodoroMins,
    quizSecs = quizSecs
)

fun Lecture.toEntity(): LectureEntity = LectureEntity(
    id = id,
    subjectKey = subject.key,
    title = title,
    hours = hours,
    normalHours = normalHours,
    minHours = minHours,
    pagesRef = pagesRef,
    link = link,
    extraLinksJoined = extraLinks.joinToString(LINK_SEPARATOR),
    videoDone = videoDone,
    summaryDone = summaryDone,
    bookDone = bookDone,
    mcqDone = mcqDone,
    orderIndex = orderIndex,
    note = note,
    confidence = confidence,
    actualMins = actualMins,
    videoLastSec = videoLastSec,
    watchedSecs = watchedSecs,
    localVideoUri = localVideoUri,
    splitsJson = encodeSplits(splits),
    pomodoroMins = pomodoroMins,
    quizSecs = quizSecs
)

fun MistakeEntity.toDomain(): MistakeItem = MistakeItem(
    id = id,
    subject = Subject.fromKey(subjectKey),
    lectureId = lectureId,
    source = source,
    reason = reason,
    text = text,
    resolved = resolved,
    createdAt = createdAt
)

fun MistakeItem.toEntity(): MistakeEntity = MistakeEntity(
    id = id,
    subjectKey = subject.key,
    lectureId = lectureId,
    source = source,
    reason = reason,
    text = text,
    resolved = resolved,
    createdAt = createdAt
)

fun ScheduleSlotEntity.toDomain(): ScheduleSlot = ScheduleSlot(
    id = id,
    date = date,
    type = SlotType.fromKey(typeKey),
    lectureId = lectureId,
    subject = subjectKey?.let { Subject.fromKey(it) },
    title = title,
    startMin = startMin,
    endMin = endMin,
    mins = mins,
    isArchivedDone = isArchivedDone,
    isExamDaySlot = isExamDaySlot,
    orderIndex = orderIndex
)

fun ScheduleSlot.toEntity(): ScheduleSlotEntity = ScheduleSlotEntity(
    id = 0L,
    date = date,
    typeKey = type.key,
    lectureId = lectureId,
    subjectKey = subject?.key,
    title = title,
    startMin = startMin,
    endMin = endMin,
    mins = mins,
    isArchivedDone = isArchivedDone,
    isExamDaySlot = isExamDaySlot,
    orderIndex = orderIndex
)

fun List<ScheduleSlot>.groupToDays(): List<DaySchedule> {
    if (isEmpty()) return emptyList()
    return groupBy { it.date }
        .toSortedMap()
        .map { (date, dayList) ->
            DaySchedule(
                date = date,
                isExamDay = dayList.any { it.isExamDaySlot || it.type == SlotType.EXAM },
                slots = dayList.filter { !it.isArchivedDone }.sortedBy { it.orderIndex },
                doneSlots = dayList.filter { it.isArchivedDone }.sortedBy { it.orderIndex }
            )
        }
}
