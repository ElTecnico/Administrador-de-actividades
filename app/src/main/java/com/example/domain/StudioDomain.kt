package com.example.domain

import com.example.data.local.ActivityEntity
import com.example.data.local.MonthlyPaymentEntity
import com.example.data.local.OneOffSessionEntity
import com.example.data.local.RoomEntity
import com.example.data.local.ScheduleTemplateEntity
import com.example.data.local.StudentEntity
import com.example.data.local.StudioSettingsEntity
import java.text.Normalizer
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

val DAYS_ES = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado")

val MONTHS_ES = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

enum class AttendanceStatus(val key: String, val label: String) {
    PENDING("pending", "Pendiente"),
    PRESENT("present", "Presente"),
    RECOVERY("recovery", "Recuperación"),
    EXCUSED("excused", "Ausente c/ aviso"),
    NO_SHOW("no_show", "Ausente s/ aviso");

    companion object {
        fun fromKey(key: String?): AttendanceStatus =
            entries.firstOrNull { it.key == key } ?: PENDING
    }
}

enum class TrafficLightCode {
    GREEN, YELLOW, RED, PENDING_EARLY
}

data class TrafficLightInfo(
    val code: TrafficLightCode,
    val label: String,
    val detail: String,
    val amount: Int
)

data class ResolvedSession(
    val key: String,
    val templateId: String?,
    val oneOff: Boolean,
    val date: String,
    val time: String,
    val duration: Int,
    val roomId: String,
    val activityId: String,
    val teacherId: String,
    val cancelled: Boolean
)

object StudioDomain {
    private val esArLocale: Locale = Locale("es", "AR")

    fun normalizeEs(input: String?): String {
        if (input.isNullOrBlank()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .trim()
            .lowercase(Locale("es"))
    }

    fun formatARS(amount: Int): String {
        val nf = NumberFormat.getIntegerInstance(esArLocale)
        return "$" + nf.format(amount.toLong())
    }

    private fun calendarFromIso(dateIso: String): Calendar {
        val parts = dateIso.split("-")
        val cal = Calendar.getInstance()
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null) {
                cal.set(y, m - 1, d, 12, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
            }
        }
        return cal
    }

    private fun isoFromCalendar(cal: Calendar): String =
        "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )

    fun todayISO(): String = isoFromCalendar(Calendar.getInstance())

    fun monthKeyOf(dateIso: String? = null): String {
        return if (!dateIso.isNullOrBlank() && dateIso.length >= 7) {
            dateIso.substring(0, 7)
        } else {
            val cal = Calendar.getInstance()
            "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        }
    }

    fun shiftMonthKey(ym: String, delta: Int): String {
        val parts = ym.split("-")
        val cal = Calendar.getInstance()
        val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        cal.set(year, month, 1, 12, 0, 0)
        cal.add(Calendar.MONTH, delta)
        return "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun prettyMonth(ym: String): String {
        val parts = ym.split("-")
        val cal = Calendar.getInstance()
        val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val month = parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)
        val name = MONTHS_ES[(month - 1).coerceIn(0, 11)]
        return "$name $year"
    }

    fun dayOf(dateIso: String): String {
        val cal = calendarFromIso(dateIso)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Lunes"
            Calendar.TUESDAY -> "Martes"
            Calendar.WEDNESDAY -> "Miércoles"
            Calendar.THURSDAY -> "Jueves"
            Calendar.FRIDAY -> "Viernes"
            Calendar.SATURDAY -> "Sábado"
            Calendar.SUNDAY -> "Domingo"
            else -> "Lunes"
        }
    }

    fun weekDatesFor(dateIso: String): List<Pair<String, String>> {
        val cal = calendarFromIso(dateIso)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val mondayOffset = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
        cal.add(Calendar.DAY_OF_MONTH, mondayOffset)
        return DAYS_ES.map { dayName ->
            val iso = isoFromCalendar(cal)
            cal.add(Calendar.DAY_OF_MONTH, 1)
            dayName to iso
        }
    }

    fun minutesOf(hhmm: String?): Int {
        val m = Regex("^(\\d{2}):(\\d{2})$").find(hhmm ?: "") ?: return 0
        val h = m.groupValues[1].toIntOrNull() ?: 0
        val min = m.groupValues[2].toIntOrNull() ?: 0
        return h * 60 + min
    }

    fun isAfternoon(hhmm: String?): Boolean = minutesOf(hhmm) >= 13 * 60

    fun getStudentFee(
        student: StudentEntity,
        rooms: List<RoomEntity>,
        activities: List<ActivityEntity>
    ): Int {
        val custom = student.customPrice
        if (student.isCustomPlan && custom != null && custom > 0) {
            return custom
        }
        val room = rooms.firstOrNull { it.id == student.roomId } ?: rooms.firstOrNull()
        val act = activities.firstOrNull { it.id == student.activityId } ?: activities.firstOrNull()
        val maxFreq = act?.maxWeekly ?: 3
        val freq = min(maxFreq, max(1, student.weeklyPlan))
        val planPrice = room?.priceFor(freq)
        if (planPrice != null && planPrice > 0) return planPrice
        val base1 = room?.price1x?.takeIf { it > 0 } ?: 24000
        return base1 * freq
    }

    fun getStudentPlanLabel(
        student: StudentEntity,
        activities: List<ActivityEntity>
    ): String {
        if (student.isCustomPlan) {
            return if (student.customDescription.isNotBlank()) {
                "Personalizado · ${student.customDescription}"
            } else {
                "Plan Personalizado"
            }
        }
        val actName = activities.firstOrNull { it.id == student.activityId }?.name
            ?: activities.firstOrNull()?.name
            ?: "Actividad"
        return "$actName · ${max(1, student.weeklyPlan)}x/sem"
    }

    fun getTrafficLight(
        student: StudentEntity,
        ym: String,
        payment: MonthlyPaymentEntity?,
        settings: StudioSettingsEntity,
        rooms: List<RoomEntity>,
        activities: List<ActivityEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): TrafficLightInfo {
        val fee = getStudentFee(student, rooms, activities)
        if (payment != null && payment.paid) {
            val detail = if (payment.paidAt.length >= 10) {
                "Abonado ${payment.paidAt.substring(5)}"
            } else {
                "Al día"
            }
            return TrafficLightInfo(
                code = TrafficLightCode.GREEN,
                label = "Pagó",
                detail = detail,
                amount = payment.amount.takeIf { it > 0 } ?: fee
            )
        }

        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val parts = ym.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: nowCal.get(Calendar.YEAR)
        val monthIdx = (parts.getOrNull(1)?.toIntOrNull() ?: (nowCal.get(Calendar.MONTH) + 1)) - 1

        val monthCal = Calendar.getInstance().apply {
            set(year, monthIdx, 1, 12, 0, 0)
        }
        val maxDayInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val dueDay = settings.dueDay.coerceIn(1, maxDayInMonth)
        val warnHours = settings.warningHours.coerceAtLeast(1)

        val deadline = Calendar.getInstance().apply {
            set(year, monthIdx, dueDay, 23, 59, 59)
            set(Calendar.MILLISECOND, 0)
        }

        val refMillis = if (settings.simulatedDay != null) {
            val simDay = settings.simulatedDay.coerceIn(1, maxDayInMonth)
            Calendar.getInstance().apply {
                set(year, monthIdx, simDay, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        } else {
            nowMillis
        }

        val hoursLeft = (deadline.timeInMillis - refMillis) / 3600000.0

        if (hoursLeft < 0.0) {
            val daysOver = max(1, ceil(abs(hoursLeft) / 24.0).toInt())
            return TrafficLightInfo(
                code = TrafficLightCode.RED,
                label = "Vencido",
                detail = "Venció hace ${daysOver}d (día $dueDay)",
                amount = fee
            )
        }

        if (hoursLeft <= warnHours) {
            val hrs = max(1, hoursLeft.roundToInt())
            return TrafficLightInfo(
                code = TrafficLightCode.YELLOW,
                label = "Vence en $hrs hs",
                detail = "Faltan ≤$warnHours hs para el día $dueDay",
                amount = fee
            )
        }

        return TrafficLightInfo(
            code = TrafficLightCode.PENDING_EARLY,
            label = "Pendiente",
            detail = "Vence el día $dueDay",
            amount = fee
        )
    }

    fun buildWhatsAppMessage(
        student: StudentEntity,
        ym: String,
        tl: TrafficLightInfo,
        settings: StudioSettingsEntity
    ): String {
        val monthName = prettyMonth(ym)
        val amountStr = formatARS(tl.amount)
        val dueDay = settings.dueDay.coerceAtLeast(1)
        val warnHours = settings.warningHours.coerceAtLeast(1)
        return when (tl.code) {
            TrafficLightCode.GREEN ->
                "Hola ${student.name}! Te confirmamos que registramos tu pago de $monthName ($amountStr) en ${settings.studio}. ¡Muchas gracias!"
            TrafficLightCode.YELLOW ->
                "Hola ${student.name}! Te recordamos que faltan menos de $warnHours hs para el vencimiento del día $dueDay de tu cuota de $monthName ($amountStr). ¡Cualquier duda avisanos!"
            TrafficLightCode.RED ->
                "Hola ${student.name}! Te avisamos que tu cuota de $monthName ($amountStr) figura vencida desde el día $dueDay. Por favor avisanos cuando puedas regularizarla. ¡Gracias!"
            TrafficLightCode.PENDING_EARLY ->
                "Hola ${student.name}! Te recordamos el valor de tu cuota de $monthName ($amountStr) con vencimiento el día $dueDay. ¡Saludos de ${settings.studio}!"
        }
    }

    fun getSessionsForDate(
        dateIso: String,
        templates: List<ScheduleTemplateEntity>,
        oneOffSessions: List<OneOffSessionEntity>,
        overridesMap: Map<String, Pair<Boolean, Boolean>>
    ): List<ResolvedSession> {
        val day = dayOf(dateIso)
        val list = mutableListOf<ResolvedSession>()
        for (t in templates) {
            if (!t.active || t.day != day) continue
            val key = "$dateIso|${t.id}"
            val (cancelled, hidden) = overridesMap[key] ?: (false to false)
            if (hidden) continue
            list.add(
                ResolvedSession(
                    key = key,
                    templateId = t.id,
                    oneOff = false,
                    date = dateIso,
                    time = t.time,
                    duration = t.duration,
                    roomId = t.roomId,
                    activityId = t.activityId,
                    teacherId = t.teacherId,
                    cancelled = cancelled
                )
            )
        }
        for (s in oneOffSessions) {
            if (s.date != dateIso || s.hidden) continue
            list.add(
                ResolvedSession(
                    key = s.id,
                    templateId = null,
                    oneOff = true,
                    date = s.date,
                    time = s.time,
                    duration = s.duration,
                    roomId = s.roomId,
                    activityId = s.activityId,
                    teacherId = s.teacherId,
                    cancelled = s.cancelled
                )
            )
        }
        return list.sortedBy { minutesOf(it.time) }
    }

    fun buildLauraReportText(
        viewDate: String,
        sessions: List<ResolvedSession>,
        rosters: Map<String, List<StudentEntity>>,
        attendanceMap: Map<Pair<String, String>, AttendanceStatus>,
        trafficLights: Map<String, TrafficLightInfo>,
        rooms: List<RoomEntity>,
        settings: StudioSettingsEntity
    ): String {
        val lines = mutableListOf("*${settings.studio} · Reporte $viewDate (${dayOf(viewDate)})*")
        for (s in sessions) {
            val students = rosters[s.key].orEmpty()
            val pres = students.count { st ->
                val stAtt = attendanceMap[s.key to st.id] ?: AttendanceStatus.PENDING
                stAtt == AttendanceStatus.PRESENT || stAtt == AttendanceStatus.RECOVERY
            }
            val room = rooms.firstOrNull { it.id == s.roomId }
            val cap = room?.capacity ?: 7
            lines.add("\n*${s.time} (${room?.name ?: "Sala"})*: $pres/$cap presentes")
            for (st in students) {
                val att = attendanceMap[s.key to st.id] ?: AttendanceStatus.PENDING
                val tl = trafficLights[st.id]
                val icon = if (att == AttendanceStatus.PRESENT || att == AttendanceStatus.RECOVERY) "✅" else "⬜"
                val payIcon = when (tl?.code) {
                    TrafficLightCode.GREEN -> "🟢"
                    TrafficLightCode.RED -> "🔴"
                    else -> "🟡"
                }
                lines.add("  $icon ${st.name} $payIcon")
            }
        }
        return lines.joinToString("\n")
    }

    fun buildDailyCopyText(
        sessions: List<ResolvedSession>,
        rosters: Map<String, List<StudentEntity>>,
        attendanceMap: Map<Pair<String, String>, AttendanceStatus>,
        rooms: List<RoomEntity>
    ): String {
        return sessions.joinToString("\n") { s ->
            val students = rosters[s.key].orEmpty()
            val pres = students.count { st ->
                val att = attendanceMap[s.key to st.id] ?: AttendanceStatus.PENDING
                att == AttendanceStatus.PRESENT || att == AttendanceStatus.RECOVERY
            }
            val cap = rooms.firstOrNull { it.id == s.roomId }?.capacity ?: 7
            val names = students.joinToString(", ") { it.name }
            "${s.time} ($pres/$cap): $names"
        }
    }
}
