package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StudioSettingsEntity::class,
        RoomEntity::class,
        ActivityEntity::class,
        TeacherEntity::class,
        CustomPresetEntity::class,
        StudentEntity::class,
        ScheduleTemplateEntity::class,
        EnrollmentEntity::class,
        OneOffSessionEntity::class,
        SessionOverrideEntity::class,
        SessionExclusionEntity::class,
        BookingEntity::class,
        AttendanceEntity::class,
        MonthlyPaymentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun studioDao(): StudioDao

    companion object {
        @Volatile
        private var INSTANCE: StudioDatabase? = null

        fun getInstance(context: Context): StudioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "pilates_actividades.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
