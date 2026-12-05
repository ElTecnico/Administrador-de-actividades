package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "studio_settings")
data class StudioSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val studio: String = "Pilates Saavedra",
    val opening: String = "07:00",
    val closing: String = "22:00",
    val duration: Int = 60,
    val lauraPhone: String = "+5491121602742",
    val dueDay: Int = 10,
    val warningHours: Int = 40,
    val simulatedDay: Int? = null,
    val pinCode: String = ""
)

@Entity(tableName = "rooms")
data class RoomEntity(
    @PrimaryKey val id: String,
    val name: String,
    val capacity: Int,
    val defaultActivityId: String,
    val active: Boolean = true,
    val price1x: Int = 24000,
    val price2x: Int = 36000,
    val price3x: Int = 46000,
    val price4x: Int = 0
) {
    fun priceFor(freq: Int): Int? = when (freq) {
        1 -> price1x.takeIf { it > 0 }
        2 -> price2x.takeIf { it > 0 }
        3 -> price3x.takeIf { it > 0 }
        4 -> price4x.takeIf { it > 0 }
        else -> null
    }
}

@Entity(tableName = "activities")
data class ActivityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val maxWeekly: Int,
    val active: Boolean = true
)

@Entity(tableName = "teachers")
data class TeacherEntity(
    @PrimaryKey val id: String,
    val name: String,
    val active: Boolean = true
)

@Entity(tableName = "custom_presets")
data class CustomPresetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val price: Int
)

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String = "",
    val activityId: String,
    val roomId: String,
    val weeklyPlan: Int = 2,
    val isCustomPlan: Boolean = false,
    val customDescription: String = "",
    val customPrice: Int? = null,
    val active: Boolean = true,
    val notes: String = ""
)

@Entity(tableName = "schedule_templates")
data class ScheduleTemplateEntity(
    @PrimaryKey val id: String,
    val day: String,
    val time: String,
    val duration: Int = 60,
    val roomId: String,
    val activityId: String,
    val teacherId: String = "t_laura",
    val active: Boolean = true
)

@Entity(tableName = "enrollments", primaryKeys = ["templateId", "studentId"])
data class EnrollmentEntity(
    val templateId: String,
    val studentId: String
)

@Entity(tableName = "one_off_sessions")
data class OneOffSessionEntity(
    @PrimaryKey val id: String,
    val date: String,
    val time: String,
    val duration: Int = 60,
    val roomId: String,
    val activityId: String,
    val teacherId: String = "t_laura",
    val cancelled: Boolean = false,
    val hidden: Boolean = false
)

@Entity(tableName = "session_overrides")
data class SessionOverrideEntity(
    @PrimaryKey val sessionKey: String,
    val cancelled: Boolean = false,
    val hidden: Boolean = false
)

@Entity(tableName = "session_exclusions", primaryKeys = ["sessionKey", "studentId"])
data class SessionExclusionEntity(
    val sessionKey: String,
    val studentId: String
)

@Entity(tableName = "bookings", primaryKeys = ["sessionKey", "studentId"])
data class BookingEntity(
    val sessionKey: String,
    val studentId: String
)

@Entity(tableName = "attendance", primaryKeys = ["sessionKey", "studentId"])
data class AttendanceEntity(
    val sessionKey: String,
    val studentId: String,
    val status: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "monthly_payments", primaryKeys = ["ym", "studentId"])
data class MonthlyPaymentEntity(
    val ym: String,
    val studentId: String,
    val paid: Boolean = false,
    val paidAmount: Int = 0,
    val paidAt: String = "",
    val method: String = "",
    val amount: Int = 0
)
