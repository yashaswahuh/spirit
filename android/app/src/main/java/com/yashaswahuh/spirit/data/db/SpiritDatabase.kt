package com.yashaswahuh.spirit.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.yashaswahuh.spirit.data.model.*

@Database(
    entities = [
        ProfileEntity::class,
        ProgramEntity::class,
        GradingSchemeEntity::class,
        TermEntity::class,
        CourseEntity::class,
        TimetableVersionEntity::class,
        TimetableSlotEntity::class,
        TimetableOverrideEntity::class,
        CalendarEventEntity::class,
        AttendanceRecordEntity::class,
        AssessmentComponentEntity::class,
        MarkEntity::class,
        GradeResultEntity::class,
        TaskEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(SpiritConverters::class)
abstract class SpiritDatabase : RoomDatabase() {
    abstract fun spiritDao(): SpiritDao

    companion object {
        @Volatile
        private var INSTANCE: SpiritDatabase? = null

        fun getInstance(context: Context): SpiritDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SpiritDatabase::class.java,
                    "spirit_native.db"
                )
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
