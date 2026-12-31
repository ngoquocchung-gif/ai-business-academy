package com.ngoquocchung.aibusinessacademy.data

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

@Entity(tableName = "progress")
data class ProgressRow(@PrimaryKey val lessonId: String, val step: Int, val done: Boolean, val updatedAt: Long)

@Entity(tableName = "journal")
data class JournalRow(@PrimaryKey(autoGenerate = true) val id: Long = 0, val lessonId: String, val title: String, val content: String, val createdAt: Long)

@Entity(tableName = "schedule")
data class ScheduleRow(@PrimaryKey(autoGenerate = true) val id: Long = 0, val day: Long, val time: String, val channel: String, val title: String, val done: Boolean = false)

@Entity(tableName = "favorite")
data class FavoriteRow(@PrimaryKey val promptId: String)

@Entity(tableName = "day_log")
data class DayRow(@PrimaryKey val day: Long, val minutes: Int, val xp: Int)

@Entity(tableName = "task_done", primaryKeys = ["day", "taskId"])
data class TaskRow(val day: Long, val taskId: String)

@Entity(tableName = "event")
data class EventRow(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val detail: String, val at: Long)

@Dao
interface AcademyDao {
    @Query("SELECT * FROM progress") fun progress(): Flow<List<ProgressRow>>
    @Query("SELECT * FROM progress WHERE lessonId = :id") suspend fun progressOf(id: String): ProgressRow?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putProgress(row: ProgressRow)

    @Query("SELECT * FROM journal ORDER BY createdAt DESC") fun journal(): Flow<List<JournalRow>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putJournal(row: JournalRow): Long
    @Query("DELETE FROM journal WHERE id = :id") suspend fun deleteJournal(id: Long)

    @Query("SELECT * FROM schedule ORDER BY day, time") fun schedule(): Flow<List<ScheduleRow>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSchedule(rows: List<ScheduleRow>)
    @Query("DELETE FROM schedule WHERE id = :id") suspend fun deleteSchedule(id: Long)

    @Query("SELECT promptId FROM favorite") fun favorites(): Flow<List<String>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun addFavorite(row: FavoriteRow)
    @Query("DELETE FROM favorite WHERE promptId = :id") suspend fun removeFavorite(id: String)

    @Query("SELECT * FROM day_log ORDER BY day") fun days(): Flow<List<DayRow>>
    @Query("SELECT * FROM day_log WHERE day = :day") suspend fun dayOf(day: Long): DayRow?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putDay(row: DayRow)
    @Transaction suspend fun addToDay(day: Long, minutes: Int, xp: Int) {
        val old = dayOf(day) ?: DayRow(day, 0, 0)
        putDay(DayRow(day, old.minutes + minutes, maxOf(0, old.xp + xp)))
    }

    @Query("SELECT * FROM task_done") fun tasksDone(): Flow<List<TaskRow>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun addTask(row: TaskRow): Long
    @Query("DELETE FROM task_done WHERE day = :day AND taskId = :id") suspend fun removeTask(day: Long, id: String): Int

    @Insert suspend fun addEvent(row: EventRow)
    @Query("SELECT * FROM event ORDER BY id LIMIT 100") suspend fun events(): List<EventRow>
    @Query("DELETE FROM event WHERE id <= :id") suspend fun deleteEvents(id: Long)
    @Query("DELETE FROM event") suspend fun clearEvents()
}

@Database(
    entities = [ProgressRow::class, JournalRow::class, ScheduleRow::class, FavoriteRow::class, DayRow::class, TaskRow::class, EventRow::class],
    version = 1, exportSchema = true,
)
abstract class AcademyDb : RoomDatabase() {
    abstract fun dao(): AcademyDao
    companion object {
        fun open(context: Context): AcademyDb = Room.databaseBuilder(context, AcademyDb::class.java, "academy.db").build()
    }
}
