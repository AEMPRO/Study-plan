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
    val orderIndex: Int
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

    @Transaction
    suspend fun replaceSchedule(slots: List<ScheduleSlotEntity>) {
        clearScheduleSlots()
        if (slots.isNotEmpty()) {
            insertScheduleSlots(slots)
        }
    }

    @Transaction
    suspend fun resetAll(lectures: List<LectureEntity>, slots: List<ScheduleSlotEntity>) {
        clearLectures()
        clearScheduleSlots()
        upsertLectures(lectures)
        if (slots.isNotEmpty()) {
            insertScheduleSlots(slots)
        }
    }
}

@Database(
    entities = [LectureEntity::class, ScheduleSlotEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun plannerDao(): PlannerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "repro_planner_db"
                ).build().also { INSTANCE = it }
            }
    }
}

private const val LINK_SEPARATOR = "|||"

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
    orderIndex = orderIndex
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
    orderIndex = orderIndex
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
