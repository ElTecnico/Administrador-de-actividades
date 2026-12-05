package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioDao {
    @Query("SELECT * FROM studio_settings WHERE id = 1")
    fun observeSettings(): Flow<StudioSettingsEntity?>

    @Query("SELECT * FROM studio_settings WHERE id = 1")
    suspend fun getSettingsOnce(): StudioSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: StudioSettingsEntity)

    @Query("SELECT * FROM rooms")
    fun observeRooms(): Flow<List<RoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoom(room: RoomEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRooms(rooms: List<RoomEntity>)

    @Query("SELECT * FROM activities")
    fun observeActivities(): Flow<List<ActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivity(activity: ActivityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivities(activities: List<ActivityEntity>)

    @Query("SELECT * FROM teachers")
    fun observeTeachers(): Flow<List<TeacherEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTeachers(teachers: List<TeacherEntity>)

    @Query("SELECT * FROM custom_presets")
    fun observeCustomPresets(): Flow<List<CustomPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreset(preset: CustomPresetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPresets(presets: List<CustomPresetEntity>)

    @Query("DELETE FROM custom_presets WHERE id = :id")
    suspend fun deletePresetById(id: String)

    @Query("SELECT * FROM students")
    fun observeStudents(): Flow<List<StudentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudents(students: List<StudentEntity>)

    @Query("SELECT * FROM schedule_templates")
    fun observeTemplates(): Flow<List<ScheduleTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: ScheduleTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplates(templates: List<ScheduleTemplateEntity>)

    @Query("UPDATE schedule_templates SET active = :active WHERE id = :id")
    suspend fun setTemplateActive(id: String, active: Boolean)

    @Query("SELECT * FROM enrollments")
    fun observeEnrollments(): Flow<List<EnrollmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEnrollment(enrollment: EnrollmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEnrollments(enrollments: List<EnrollmentEntity>)

    @Query("DELETE FROM enrollments WHERE templateId = :templateId AND studentId = :studentId")
    suspend fun deleteEnrollment(templateId: String, studentId: String)

    @Query("SELECT * FROM one_off_sessions")
    fun observeOneOffSessions(): Flow<List<OneOffSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOneOffSession(session: OneOffSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOneOffSessions(sessions: List<OneOffSessionEntity>)

    @Query("SELECT * FROM session_overrides")
    fun observeOverrides(): Flow<List<SessionOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverrides(overrides: List<SessionOverrideEntity>)

    @Query("SELECT * FROM session_exclusions")
    fun observeExclusions(): Flow<List<SessionExclusionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExclusions(exclusions: List<SessionExclusionEntity>)

    @Query("SELECT * FROM bookings")
    fun observeBookings(): Flow<List<BookingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBooking(booking: BookingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookings(bookings: List<BookingEntity>)

    @Query("DELETE FROM bookings WHERE sessionKey = :sessionKey AND studentId = :studentId")
    suspend fun deleteBooking(sessionKey: String, studentId: String)

    @Query("SELECT * FROM attendance")
    fun observeAttendance(): Flow<List<AttendanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(attendance: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendanceList(list: List<AttendanceEntity>)

    @Query("SELECT * FROM monthly_payments")
    fun observePayments(): Flow<List<MonthlyPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(payment: MonthlyPaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayments(payments: List<MonthlyPaymentEntity>)

    @Query("DELETE FROM studio_settings") suspend fun clearSettings()
    @Query("DELETE FROM rooms") suspend fun clearRooms()
    @Query("DELETE FROM activities") suspend fun clearActivities()
    @Query("DELETE FROM teachers") suspend fun clearTeachers()
    @Query("DELETE FROM custom_presets") suspend fun clearPresets()
    @Query("DELETE FROM students") suspend fun clearStudents()
    @Query("DELETE FROM schedule_templates") suspend fun clearTemplates()
    @Query("DELETE FROM enrollments") suspend fun clearEnrollments()
    @Query("DELETE FROM one_off_sessions") suspend fun clearOneOffSessions()
    @Query("DELETE FROM session_overrides") suspend fun clearOverrides()
    @Query("DELETE FROM session_exclusions") suspend fun clearExclusions()
    @Query("DELETE FROM bookings") suspend fun clearBookings()
    @Query("DELETE FROM attendance") suspend fun clearAttendance()
    @Query("DELETE FROM monthly_payments") suspend fun clearPayments()

    @Transaction
    suspend fun replaceAllData(
        settings: StudioSettingsEntity,
        rooms: List<RoomEntity>,
        activities: List<ActivityEntity>,
        teachers: List<TeacherEntity>,
        presets: List<CustomPresetEntity>,
        students: List<StudentEntity>,
        templates: List<ScheduleTemplateEntity>,
        enrollments: List<EnrollmentEntity>,
        oneOffSessions: List<OneOffSessionEntity>,
        overrides: List<SessionOverrideEntity>,
        exclusions: List<SessionExclusionEntity>,
        bookings: List<BookingEntity>,
        attendance: List<AttendanceEntity>,
        payments: List<MonthlyPaymentEntity>
    ) {
        clearSettings()
        clearRooms()
        clearActivities()
        clearTeachers()
        clearPresets()
        clearStudents()
        clearTemplates()
        clearEnrollments()
        clearOneOffSessions()
        clearOverrides()
        clearExclusions()
        clearBookings()
        clearAttendance()
        clearPayments()

        upsertSettings(settings)
        upsertRooms(rooms)
        upsertActivities(activities)
        upsertTeachers(teachers)
        upsertPresets(presets)
        upsertStudents(students)
        upsertTemplates(templates)
        upsertEnrollments(enrollments)
        upsertOneOffSessions(oneOffSessions)
        upsertOverrides(overrides)
        upsertExclusions(exclusions)
        upsertBookings(bookings)
        upsertAttendanceList(attendance)
        upsertPayments(payments)
    }
}
