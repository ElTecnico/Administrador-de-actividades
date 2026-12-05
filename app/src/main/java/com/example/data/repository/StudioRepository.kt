package com.example.data.repository

import com.example.data.local.ActivityEntity
import com.example.data.local.AttendanceEntity
import com.example.data.local.BookingEntity
import com.example.data.local.CustomPresetEntity
import com.example.data.local.EnrollmentEntity
import com.example.data.local.InitialSeedData
import com.example.data.local.MonthlyPaymentEntity
import com.example.data.local.OneOffSessionEntity
import com.example.data.local.RoomEntity
import com.example.data.local.ScheduleTemplateEntity
import com.example.data.local.SessionExclusionEntity
import com.example.data.local.SessionOverrideEntity
import com.example.data.local.StudentEntity
import com.example.data.local.StudioDao
import com.example.data.local.StudioSettingsEntity
import com.example.data.local.TeacherEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject

data class StudioSnapshot(
    val settings: StudioSettingsEntity = StudioSettingsEntity(),
    val rooms: List<RoomEntity> = emptyList(),
    val activities: List<ActivityEntity> = emptyList(),
    val teachers: List<TeacherEntity> = emptyList(),
    val presets: List<CustomPresetEntity> = emptyList(),
    val students: List<StudentEntity> = emptyList(),
    val templates: List<ScheduleTemplateEntity> = emptyList(),
    val enrollments: List<EnrollmentEntity> = emptyList(),
    val oneOffSessions: List<OneOffSessionEntity> = emptyList(),
    val overrides: List<SessionOverrideEntity> = emptyList(),
    val exclusions: List<SessionExclusionEntity> = emptyList(),
    val bookings: List<BookingEntity> = emptyList(),
    val attendance: List<AttendanceEntity> = emptyList(),
    val payments: List<MonthlyPaymentEntity> = emptyList()
)

class StudioRepository(private val dao: StudioDao) {

    @Suppress("UNCHECKED_CAST")
    val snapshotFlow: Flow<StudioSnapshot> = combine(
        dao.observeSettings(),
        dao.observeRooms(),
        dao.observeActivities(),
        dao.observeTeachers(),
        dao.observeCustomPresets(),
        dao.observeStudents(),
        dao.observeTemplates(),
        dao.observeEnrollments(),
        dao.observeOneOffSessions(),
        dao.observeOverrides(),
        dao.observeExclusions(),
        dao.observeBookings(),
        dao.observeAttendance(),
        dao.observePayments()
    ) { values: Array<Any?> ->
        StudioSnapshot(
            settings = (values[0] as? StudioSettingsEntity) ?: StudioSettingsEntity(),
            rooms = values[1] as List<RoomEntity>,
            activities = values[2] as List<ActivityEntity>,
            teachers = values[3] as List<TeacherEntity>,
            presets = values[4] as List<CustomPresetEntity>,
            students = values[5] as List<StudentEntity>,
            templates = values[6] as List<ScheduleTemplateEntity>,
            enrollments = values[7] as List<EnrollmentEntity>,
            oneOffSessions = values[8] as List<OneOffSessionEntity>,
            overrides = values[9] as List<SessionOverrideEntity>,
            exclusions = values[10] as List<SessionExclusionEntity>,
            bookings = values[11] as List<BookingEntity>,
            attendance = values[12] as List<AttendanceEntity>,
            payments = values[13] as List<MonthlyPaymentEntity>
        )
    }

    suspend fun ensureSeeded() {
        if (dao.getSettingsOnce() != null) return
        val seed = InitialSeedData.create()
        dao.replaceAllData(
            settings = seed.settings,
            rooms = seed.rooms,
            activities = seed.activities,
            teachers = seed.teachers,
            presets = seed.presets,
            students = seed.students,
            templates = seed.templates,
            enrollments = seed.enrollments,
            oneOffSessions = emptyList(),
            overrides = emptyList(),
            exclusions = emptyList(),
            bookings = emptyList(),
            attendance = emptyList(),
            payments = seed.payments
        )
    }

    suspend fun saveSettings(settings: StudioSettingsEntity) = dao.upsertSettings(settings)

    suspend fun saveStudent(student: StudentEntity) = dao.upsertStudent(student)

    suspend fun saveEnrollment(templateId: String, studentId: String) =
        dao.upsertEnrollment(EnrollmentEntity(templateId, studentId))

    suspend fun removeEnrollment(templateId: String, studentId: String) =
        dao.deleteEnrollment(templateId, studentId)

    suspend fun saveRoom(room: RoomEntity) = dao.upsertRoom(room)

    suspend fun saveActivity(activity: ActivityEntity) = dao.upsertActivity(activity)

    suspend fun savePreset(preset: CustomPresetEntity) = dao.upsertPreset(preset)

    suspend fun deletePreset(id: String) = dao.deletePresetById(id)

    suspend fun saveTemplate(template: ScheduleTemplateEntity) = dao.upsertTemplate(template)

    suspend fun setTemplateActive(id: String, active: Boolean) = dao.setTemplateActive(id, active)

    suspend fun saveOneOffSession(session: OneOffSessionEntity) = dao.upsertOneOffSession(session)

    suspend fun saveBooking(sessionKey: String, studentId: String) =
        dao.upsertBooking(BookingEntity(sessionKey, studentId))

    suspend fun removeBooking(sessionKey: String, studentId: String) =
        dao.deleteBooking(sessionKey, studentId)

    suspend fun setAttendance(sessionKey: String, studentId: String, status: String) {
        dao.upsertAttendance(
            AttendanceEntity(
                sessionKey = sessionKey,
                studentId = studentId,
                status = status,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun bulkSetAttendance(sessionKey: String, studentIds: List<String>, status: String) {
        val now = System.currentTimeMillis()
        dao.upsertAttendanceList(
            studentIds.map { id ->
                AttendanceEntity(
                    sessionKey = sessionKey,
                    studentId = id,
                    status = status,
                    updatedAt = now
                )
            }
        )
    }

    suspend fun savePayment(payment: MonthlyPaymentEntity) = dao.upsertPayment(payment)

    fun serializeBackupJson(snapshot: StudioSnapshot): String {
        val root = JSONObject()
        root.put("version", 5)

        val settingsObj = JSONObject().apply {
            put("studio", snapshot.settings.studio)
            put("opening", snapshot.settings.opening)
            put("closing", snapshot.settings.closing)
            put("duration", snapshot.settings.duration)
            put("lauraPhone", snapshot.settings.lauraPhone)
            put("dueDay", snapshot.settings.dueDay)
            put("warningHours", snapshot.settings.warningHours)
            put("simulatedDay", snapshot.settings.simulatedDay ?: JSONObject.NULL)
            put("pinCode", snapshot.settings.pinCode)
        }
        root.put("settings", settingsObj)

        root.put("rooms", JSONArray().apply {
            snapshot.rooms.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("capacity", r.capacity)
                    put("defaultActivity", r.defaultActivityId)
                    put("active", r.active)
                    put("plans", JSONObject().apply {
                        if (r.price1x > 0) put("1", r.price1x)
                        if (r.price2x > 0) put("2", r.price2x)
                        if (r.price3x > 0) put("3", r.price3x)
                        if (r.price4x > 0) put("4", r.price4x)
                    })
                })
            }
        })

        root.put("activities", JSONArray().apply {
            snapshot.activities.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("maxWeekly", a.maxWeekly)
                    put("active", a.active)
                })
            }
        })

        root.put("teachers", JSONArray().apply {
            snapshot.teachers.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("active", t.active)
                })
            }
        })

        root.put("customPresets", JSONArray().apply {
            snapshot.presets.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("price", p.price)
                })
            }
        })

        root.put("students", JSONArray().apply {
            snapshot.students.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("phone", s.phone)
                    put("activityId", s.activityId)
                    put("roomId", s.roomId)
                    put("weeklyPlan", s.weeklyPlan)
                    put("isCustomPlan", s.isCustomPlan)
                    put("customDescription", s.customDescription)
                    put("customPrice", s.customPrice ?: JSONObject.NULL)
                    put("active", s.active)
                    put("notes", s.notes)
                })
            }
        })

        root.put("templates", JSONArray().apply {
            snapshot.templates.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("day", t.day)
                    put("time", t.time)
                    put("duration", t.duration)
                    put("roomId", t.roomId)
                    put("activityId", t.activityId)
                    put("teacherId", t.teacherId)
                    put("active", t.active)
                })
            }
        })

        root.put("enrollments", JSONArray().apply {
            snapshot.enrollments.forEach { e ->
                put(JSONObject().apply {
                    put("templateId", e.templateId)
                    put("studentId", e.studentId)
                })
            }
        })

        root.put("sessions", JSONArray().apply {
            snapshot.oneOffSessions.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("date", s.date)
                    put("time", s.time)
                    put("duration", s.duration)
                    put("roomId", s.roomId)
                    put("activityId", s.activityId)
                    put("teacherId", s.teacherId)
                    put("cancelled", s.cancelled)
                    put("hidden", s.hidden)
                })
            }
        })

        root.put("bookings", JSONArray().apply {
            snapshot.bookings.forEach { b ->
                put(JSONObject().apply {
                    put("key", b.sessionKey)
                    put("studentId", b.studentId)
                })
            }
        })

        val attObj = JSONObject()
        snapshot.attendance.forEach { a ->
            attObj.put("${a.sessionKey}|${a.studentId}", JSONObject().apply {
                put("status", a.status)
                put("updatedAt", a.updatedAt)
            })
        }
        root.put("attendance", attObj)

        val payObj = JSONObject()
        snapshot.payments.forEach { p ->
            payObj.put("${p.ym}|${p.studentId}", JSONObject().apply {
                put("paid", p.paid)
                put("paidAmount", p.paidAmount)
                put("paidAt", p.paidAt)
                put("method", p.method)
                put("amount", p.amount)
            })
        }
        root.put("monthlyPayments", payObj)

        return root.toString(2)
    }

    suspend fun restoreFromBackupJson(jsonText: String): Boolean {
        return runCatching {
            val root = JSONObject(jsonText)
            val sObj = root.optJSONObject("settings")
            val settings = StudioSettingsEntity(
                id = 1,
                studio = sObj?.optString("studio", "Pilates Saavedra") ?: "Pilates Saavedra",
                opening = sObj?.optString("opening", "07:00") ?: "07:00",
                closing = sObj?.optString("closing", "22:00") ?: "22:00",
                duration = sObj?.optInt("duration", 60) ?: 60,
                lauraPhone = sObj?.optString("lauraPhone", "+5491121602742") ?: "+5491121602742",
                dueDay = sObj?.optInt("dueDay", 10) ?: 10,
                warningHours = sObj?.optInt("warningHours", 40) ?: 40,
                simulatedDay = sObj?.let { if (it.isNull("simulatedDay")) null else it.optInt("simulatedDay") },
                pinCode = sObj?.optString("pinCode", "") ?: ""
            )

            val rooms = buildList {
                val arr = root.optJSONArray("rooms") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val plans = o.optJSONObject("plans")
                    add(
                        RoomEntity(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            capacity = o.optInt("capacity", 7),
                            defaultActivityId = o.optString("defaultActivity", "act_pilates"),
                            active = o.optBoolean("active", true),
                            price1x = plans?.optInt("1", 24000) ?: 24000,
                            price2x = plans?.optInt("2", 36000) ?: 36000,
                            price3x = plans?.optInt("3", 46000) ?: 46000,
                            price4x = plans?.optInt("4", 0) ?: 0
                        )
                    )
                }
            }

            val activities = buildList {
                val arr = root.optJSONArray("activities") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ActivityEntity(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            maxWeekly = o.optInt("maxWeekly", 3),
                            active = o.optBoolean("active", true)
                        )
                    )
                }
            }

            val teachers = buildList {
                val arr = root.optJSONArray("teachers") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        TeacherEntity(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            active = o.optBoolean("active", true)
                        )
                    )
                }
            }

            val presets = buildList {
                val arr = root.optJSONArray("customPresets") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CustomPresetEntity(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            price = o.optInt("price", 0)
                        )
                    )
                }
            }

            val students = buildList {
                val arr = root.optJSONArray("students") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        StudentEntity(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            phone = o.optString("phone", ""),
                            activityId = o.optString("activityId", "act_pilates"),
                            roomId = o.optString("roomId", "room1"),
                            weeklyPlan = o.optInt("weeklyPlan", 2),
                            isCustomPlan = o.optBoolean("isCustomPlan", false),
                            customDescription = o.optString("customDescription", ""),
                            customPrice = if (o.isNull("customPrice")) null else o.optInt("customPrice"),
                            active = o.optBoolean("active", true),
                            notes = o.optString("notes", "")
                        )
                    )
                }
            }

            val templates = buildList {
                val arr = root.optJSONArray("templates") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ScheduleTemplateEntity(
                            id = o.getString("id"),
                            day = o.getString("day"),
                            time = o.getString("time"),
                            duration = o.optInt("duration", 60),
                            roomId = o.optString("roomId", "room1"),
                            activityId = o.optString("activityId", "act_pilates"),
                            teacherId = o.optString("teacherId", "t_laura"),
                            active = o.optBoolean("active", true)
                        )
                    )
                }
            }

            val enrollments = buildList {
                val arr = root.optJSONArray("enrollments") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(EnrollmentEntity(o.getString("templateId"), o.getString("studentId")))
                }
            }

            val sessions = buildList {
                val arr = root.optJSONArray("sessions") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        OneOffSessionEntity(
                            id = o.getString("id"),
                            date = o.getString("date"),
                            time = o.getString("time"),
                            duration = o.optInt("duration", 60),
                            roomId = o.optString("roomId", "room1"),
                            activityId = o.optString("activityId", "act_pilates"),
                            teacherId = o.optString("teacherId", "t_laura"),
                            cancelled = o.optBoolean("cancelled", false),
                            hidden = o.optBoolean("hidden", false)
                        )
                    )
                }
            }

            val bookings = buildList {
                val arr = root.optJSONArray("bookings") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(BookingEntity(o.getString("key"), o.getString("studentId")))
                }
            }

            val attendance = buildList {
                val attObj = root.optJSONObject("attendance") ?: JSONObject()
                val keys = attObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val lastPipe = k.lastIndexOf('|')
                    if (lastPipe <= 0) continue
                    val sessionKey = k.substring(0, lastPipe)
                    val studentId = k.substring(lastPipe + 1)
                    val v = attObj.getJSONObject(k)
                    add(
                        AttendanceEntity(
                            sessionKey = sessionKey,
                            studentId = studentId,
                            status = v.optString("status", "pending"),
                            updatedAt = v.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val payments = buildList {
                val payObj = root.optJSONObject("monthlyPayments") ?: JSONObject()
                val keys = payObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val pipe = k.indexOf('|')
                    if (pipe <= 0) continue
                    val ym = k.substring(0, pipe)
                    val studentId = k.substring(pipe + 1)
                    val v = payObj.getJSONObject(k)
                    add(
                        MonthlyPaymentEntity(
                            ym = ym,
                            studentId = studentId,
                            paid = v.optBoolean("paid", false),
                            paidAmount = v.optInt("paidAmount", 0),
                            paidAt = v.optString("paidAt", ""),
                            method = v.optString("method", ""),
                            amount = v.optInt("amount", 0)
                        )
                    )
                }
            }

            if (students.isEmpty() && rooms.isEmpty()) return@runCatching false

            dao.replaceAllData(
                settings = settings,
                rooms = rooms,
                activities = activities,
                teachers = teachers,
                presets = presets,
                students = students,
                templates = templates,
                enrollments = enrollments,
                oneOffSessions = sessions,
                overrides = emptyList(),
                exclusions = emptyList(),
                bookings = bookings,
                attendance = attendance,
                payments = payments
            )
            true
        }.getOrDefault(false)
    }
}
