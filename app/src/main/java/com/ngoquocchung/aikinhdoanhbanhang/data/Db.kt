package com.ngoquocchung.aikinhdoanhbanhang.data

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
import kotlinx.coroutines.flow.Flow

// Ba bảng progress, day_log, task_done của bản cũ giữ lại để không phải nâng cấp cơ sở dữ liệu; không còn dùng.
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

@Dao
interface AcademyDao {
    @Query("SELECT * FROM journal ORDER BY createdAt DESC") fun journal(): Flow<List<JournalRow>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putJournal(row: JournalRow): Long
    @Query("DELETE FROM journal WHERE id = :id") suspend fun deleteJournal(id: Long)

    @Query("SELECT * FROM schedule ORDER BY day, time") fun schedule(): Flow<List<ScheduleRow>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSchedule(rows: List<ScheduleRow>)
    @Query("SELECT COUNT(*) FROM schedule WHERE day = :day AND done = 0") suspend fun openOn(day: Long): Int
    @Query("DELETE FROM schedule WHERE id = :id") suspend fun deleteSchedule(id: Long)

    @Query("SELECT promptId FROM favorite") fun favorites(): Flow<List<String>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun addFavorite(row: FavoriteRow)
    @Query("DELETE FROM favorite WHERE promptId = :id") suspend fun removeFavorite(id: String)
}

@Database(
    entities = [ProgressRow::class, JournalRow::class, ScheduleRow::class, FavoriteRow::class, DayRow::class, TaskRow::class],
    version = 1, exportSchema = false,
)
abstract class AcademyDb : RoomDatabase() {
    abstract fun dao(): AcademyDao
    companion object {
        fun open(context: Context): AcademyDb = Room.databaseBuilder(context, AcademyDb::class.java, "academy.db").build()
    }
}
