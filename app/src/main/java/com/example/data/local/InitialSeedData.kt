package com.example.data.local

import com.example.domain.DAYS_ES
import com.example.domain.StudioDomain

data class SeedBundle(
    val settings: StudioSettingsEntity,
    val rooms: List<RoomEntity>,
    val activities: List<ActivityEntity>,
    val teachers: List<TeacherEntity>,
    val presets: List<CustomPresetEntity>,
    val students: List<StudentEntity>,
    val templates: List<ScheduleTemplateEntity>,
    val enrollments: List<EnrollmentEntity>,
    val payments: List<MonthlyPaymentEntity>
)

object InitialSeedData {
    private val oldRosters: Map<String, Map<String, List<String>>> = linkedMapOf(
        "Lunes" to linkedMapOf(
            "08:00" to listOf("Lucia", "Adriana", "Silvia S.", "Morena", "Débora", "Patricia"),
            "09:00" to listOf("Mónica", "Graciela", "Irma", "Marcela", "Clarita", "Carlos"),
            "10:00" to listOf("Susana", "Cecilia", "Tina", "Beatriz", "Patricia G.", "Ana"),
            "17:00" to listOf("Camila Rossi", "Valeria M."),
            "18:00" to listOf("Martín Rossi", "Florencia Peña", "Carolina")
        ),
        "Martes" to linkedMapOf(
            "09:00" to listOf("Mariela", "Romina", "Solana"),
            "17:00" to listOf("Julieta K.", "Sofía L."),
            "18:00" to listOf("Martín Rossi", "Lucas B.", "Nadia P."),
            "19:00" to listOf("Valentina R.", "Elena G.")
        ),
        "Miércoles" to linkedMapOf(
            "08:00" to listOf("Débora", "Adriana", "Silvia S.", "Morena", "Melisa", "Patricia"),
            "09:00" to listOf("Mónica", "Graciela", "Marcela", "Irma", "Clarita", "Nelli"),
            "10:00" to listOf("Patricia G.", "Beatriz", "Tina", "Cecilia", "Susana", "Ana"),
            "17:00" to listOf("Camila Rossi", "Valeria M."),
            "18:00" to listOf("Martín Rossi", "Florencia Peña", "Carolina")
        ),
        "Jueves" to linkedMapOf(
            "08:00" to listOf("Alicia", "Julia", "Luciana", "Rosana / Roxana", "Patricia J.", "Ale"),
            "09:00" to listOf("Mariela", "Cintia", "Graciela", "Alejandra", "Delfina", "Melisa", "Romina"),
            "10:00" to listOf("Norma", "Grace", "Ana", "Lorena", "Marina"),
            "11:00" to listOf("Nora", "Cris", "Liliana", "Marta", "Enrique"),
            "18:00" to listOf("Julieta K.", "Lucas B.", "Nadia P."),
            "19:00" to listOf("Valentina R.", "Elena G.")
        )
    )

    private val morningByDay: Map<String, List<String>> = mapOf(
        "Lunes" to listOf("08:00", "09:00", "10:00"),
        "Martes" to listOf("09:00", "10:00"),
        "Miércoles" to listOf("08:00", "09:00", "10:00"),
        "Jueves" to listOf("08:00", "09:00", "10:00", "11:00"),
        "Viernes" to listOf("08:00", "09:00", "10:00"),
        "Sábado" to listOf("09:00", "10:00")
    )

    private val afternoonHours = listOf("17:00", "18:00", "19:00", "20:00")
    private val afternoonDays = setOf("Lunes", "Martes", "Miércoles", "Jueves")

    fun create(
        todayIso: String = StudioDomain.todayISO(),
        ym: String = StudioDomain.monthKeyOf(todayIso)
    ): SeedBundle {
        val settings = StudioSettingsEntity()

        val rooms = listOf(
            RoomEntity(
                id = "room1",
                name = "Sala 1 · Pilates Reformer",
                capacity = 7,
                defaultActivityId = "act_pilates",
                active = true,
                price1x = 24000,
                price2x = 36000,
                price3x = 46000,
                price4x = 0
            ),
            RoomEntity(
                id = "room2",
                name = "Sala 2 · Funcional / Mat",
                capacity = 10,
                defaultActivityId = "act_funcional",
                active = true,
                price1x = 18000,
                price2x = 28000,
                price3x = 36000,
                price4x = 42000
            )
        )

        val activities = listOf(
            ActivityEntity(id = "act_pilates", name = "Pilates Reformer", maxWeekly = 3, active = true),
            ActivityEntity(id = "act_funcional", name = "Entrenamiento Funcional", maxWeekly = 4, active = true),
            ActivityEntity(id = "act_stretching", name = "Stretching & Postura", maxWeekly = 2, active = true)
        )

        val teachers = listOf(
            TeacherEntity(id = "t_laura", name = "Laura (Coord.)", active = true),
            TeacherEntity(id = "t_profe2", name = "Profe Mañana / Tarde", active = true)
        )

        val presets = listOf(
            CustomPresetEntity(id = "cp_combo", title = "Combo Pilates 2x + Stretching 1x", price = 48000),
            CustomPresetEntity(id = "cp_fam", title = "Plan Familiar / Descuento 15%", price = 30600),
            CustomPresetEntity(id = "cp_libre", title = "Pase Libre Especial", price = 54000)
        )

        val templates = mutableListOf<ScheduleTemplateEntity>()
        for (day in DAYS_ES) {
            val times = morningByDay[day].orEmpty().toMutableList()
            if (day in afternoonDays) {
                times.addAll(afternoonHours)
            }
            for (time in times) {
                val daySlug = StudioDomain.normalizeEs(day).take(3)
                val timeSlug = time.replace(":", "")
                templates.add(
                    ScheduleTemplateEntity(
                        id = "tpl_${daySlug}_$timeSlug",
                        day = day,
                        time = time,
                        duration = 60,
                        roomId = "room1",
                        activityId = "act_pilates",
                        teacherId = "t_laura",
                        active = true
                    )
                )
            }
        }

        val studentsMap = linkedMapOf<String, StudentEntity>()
        val enrollments = mutableListOf<EnrollmentEntity>()
        var studentSeq = 1

        for ((day, hours) in oldRosters) {
            for ((time, names) in hours) {
                val tpl = templates.firstOrNull { it.day == day && it.time == time && it.roomId == "room1" }
                    ?: continue
                for (rawName in names) {
                    val key = StudioDomain.normalizeEs(rawName)
                    val st = studentsMap.getOrPut(key) {
                        val suffix = 31004200 + (studentSeq * 137913 % 65000000)
                        val created = StudentEntity(
                            id = "st_${studentSeq++}",
                            name = rawName,
                            phone = "54911$suffix",
                            activityId = "act_pilates",
                            roomId = "room1",
                            weeklyPlan = 2,
                            isCustomPlan = false,
                            customDescription = "",
                            customPrice = null,
                            active = true,
                            notes = ""
                        )
                        created
                    }
                    if (enrollments.none { it.templateId == tpl.id && it.studentId == st.id }) {
                        enrollments.add(EnrollmentEntity(templateId = tpl.id, studentId = st.id))
                    }
                }
            }
        }

        val finalStudents = studentsMap.values.mapIndexed { idx, st ->
            val count = enrollments.count { it.studentId == st.id }
            val weeklyPlan = count.coerceIn(1, 3)
            when {
                idx == 1 || st.name == "Martín Rossi" -> st.copy(
                    weeklyPlan = weeklyPlan,
                    isCustomPlan = true,
                    customDescription = "Combo Pilates 2x + Stretching 1x",
                    customPrice = 48000
                )
                st.name == "Patricia G." -> st.copy(
                    weeklyPlan = weeklyPlan,
                    isCustomPlan = true,
                    customDescription = "Plan Familiar / Descuento 15%",
                    customPrice = 30600
                )
                else -> st.copy(weeklyPlan = weeklyPlan)
            }
        }

        val payments = finalStudents.mapIndexed { idx, st ->
            val fee = StudioDomain.getStudentFee(st, rooms, activities)
            if (idx % 4 == 0) {
                MonthlyPaymentEntity(
                    ym = ym,
                    studentId = st.id,
                    paid = false,
                    paidAmount = 0,
                    paidAt = "",
                    method = "",
                    amount = fee
                )
            } else {
                MonthlyPaymentEntity(
                    ym = ym,
                    studentId = st.id,
                    paid = true,
                    paidAmount = fee,
                    paidAt = todayIso,
                    method = if (idx % 2 == 0) "Transferencia MP" else "Efectivo",
                    amount = fee
                )
            }
        }

        return SeedBundle(
            settings = settings,
            rooms = rooms,
            activities = activities,
            teachers = teachers,
            presets = presets,
            students = finalStudents,
            templates = templates,
            enrollments = enrollments,
            payments = payments
        )
    }
}
