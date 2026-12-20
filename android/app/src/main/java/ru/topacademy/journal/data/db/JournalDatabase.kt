package ru.topacademy.journal.data.db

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

@Entity(tableName = "cached_lessons")
data class LessonEntity(
    @PrimaryKey val id: String,
    val date: String,
    val number: Int,
    val startTime: String,
    val endTime: String,
    val subject: String,
    val topic: String,
    val teacherName: String,
    val room: String,
    val branchId: String,
    val branchName: String,
    val timeZoneId: String,
    val onlineUrl: String?,
    val classworkGrade: Int?,
    val homeworkGrade: Int?,
    val attendanceMark: String?
)

@Entity(tableName = "cached_homework")
data class HomeworkEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val title: String,
    val description: String,
    val assignedDate: String,
    val dueDate: String,
    val status: String,
    val grade: Int?,
    val maxGrade: Int,
    val teacherComment: String?,
    val teacherName: String,
    val attachmentsJson: String
)

@Dao
interface LessonDao {
    @Query("SELECT * FROM cached_lessons WHERE date BETWEEN :start AND :end ORDER BY date, startTime")
    suspend fun getByDateRange(start: String, end: String): List<LessonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<LessonEntity>)

    @Query("DELETE FROM cached_lessons WHERE date BETWEEN :start AND :end")
    suspend fun deleteRange(start: String, end: String)

    @Query("DELETE FROM cached_lessons")
    suspend fun clearAll()
}

@Dao
interface HomeworkDao {
    @Query("SELECT * FROM cached_homework ORDER BY dueDate")
    suspend fun getAll(): List<HomeworkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<HomeworkEntity>)

    @Query("DELETE FROM cached_homework")
    suspend fun clearAll()
}

@Database(
    entities = [LessonEntity::class, HomeworkEntity::class],
    version = 1,
    exportSchema = false
)
abstract class JournalDatabase : RoomDatabase() {
    abstract fun lessonDao(): LessonDao
    abstract fun homeworkDao(): HomeworkDao

    companion object {
        @Volatile
        private var INSTANCE: JournalDatabase? = null

        fun getInstance(context: Context): JournalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JournalDatabase::class.java,
                    "journal_top.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
