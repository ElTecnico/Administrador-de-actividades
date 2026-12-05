package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ActivityEntity
import com.example.data.local.CustomPresetEntity
import com.example.data.local.MonthlyPaymentEntity
import com.example.data.local.OneOffSessionEntity
import com.example.data.local.RoomEntity
import com.example.data.local.ScheduleTemplateEntity
import com.example.data.local.StudentEntity
import com.example.data.local.StudioDatabase
import com.example.data.local.StudioSettingsEntity
import com.example.data.repository.StudioRepository
import com.example.data.repository.StudioSnapshot
import com.example.domain.AttendanceStatus
import com.example.domain.DAYS_ES
import com.example.domain.ResolvedSession
import com.example.domain.StudioDomain
import com.example.domain.TrafficLightCode
import com.example.domain.TrafficLightInfo
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class MainTab(val route: String) {
    AGENDA("agenda"),
    STUDENTS("students"),
    PAYMENTS("payments"),
    EXPORT("export"),
    CONFIG("config")
}

enum class ExportFormat { PDF, CSV }

sealed interface ActiveModal {
    data class Student(val studentId: String?) : ActiveModal
    data class Room(val roomId: String?) : ActiveModal
    data class Activity(val activityId: String?) : ActiveModal
    data object Preset : ActiveModal
    data class AddBooking(val sessionKey: String) : ActiveModal
    data class Schedule(val isOneOff: Boolean) : ActiveModal
    data class Payment(val studentId: String) : ActiveModal
    data object StudioSettings : ActiveModal
}

data class PaymentExportRow(
    val name: String,
    val phone: String,
    val planLabel: String,
    val amount: Int,
    val statusLabel: String,
    val trafficCode: TrafficLightCode
)

sealed interface StudioUiEvent {
    data class ShowToast(val message: String) : StudioUiEvent
    data class CopyToClipboard(val text: String, val toastMessage: String) : StudioUiEvent
    data class OpenWhatsApp(val phone: String?, val message: String, val toastMessage: String) : StudioUiEvent
    data class ExportPdf(
        val monthKey: String,
        val studioName: String,
        val rows: List<PaymentExportRow>,
        val collected: Int,
        val pending: Int,
        val paidCount: Int,
        val totalCount: Int
    ) : StudioUiEvent
    data class ExportCsv(val fileName: String, val csvContent: String) : StudioUiEvent
    data class ExportJson(val fileName: String, val jsonContent: String) : StudioUiEvent
}

data class FilterState(
    val activeTab: MainTab = MainTab.AGENDA,
    val viewDate: String = StudioDomain.todayISO(),
    val roomFilter: String = "",
    val shiftFilter: String = "",
    val studentSearch: String = "",
    val studentTraffic: String = "all",
    val studentPlan: String = "all",
    val studentStatus: String = "active",
    val paymentSearch: String = "",
    val paymentTraffic: String = "all",
    val selectedMonth: String = StudioDomain.monthKeyOf(),
    val exportFormat: ExportFormat = ExportFormat.PDF,
    val configUnlocked: Boolean = true,
    val activeModal: ActiveModal? = null
)

data class StudioUiState(
    val isReady: Boolean = false,
    val snapshot: StudioSnapshot = StudioSnapshot(),
    val filters: FilterState = FilterState()
) {
    val settings: StudioSettingsEntity get() = snapshot.settings
    val rooms: List<RoomEntity> get() = snapshot.rooms
    val activities: List<ActivityEntity> get() = snapshot.activities
    val presets: List<CustomPresetEntity> get() = snapshot.presets
    val students: List<StudentEntity> get() = snapshot.students
    val templates: List<ScheduleTemplateEntity> get() = snapshot.templates

    fun getRoom(id: String): RoomEntity? =
        rooms.firstOrNull { it.id == id } ?: rooms.firstOrNull()

    fun getActivity(id: String): ActivityEntity? =
        activities.firstOrNull { it.id == id } ?: activities.firstOrNull()

    fun getTeacherName(id: String): String =
        snapshot.teachers.firstOrNull { it.id == id }?.name
            ?: snapshot.teachers.firstOrNull()?.name
            ?: "Laura (Coord.)"

    fun getPaymentMap(): Map<Pair<String, String>, MonthlyPaymentEntity> =
        snapshot.payments.associateBy { it.ym to it.studentId }

    fun getAttendanceMap(): Map<Pair<String, String>, AttendanceStatus> =
        snapshot.attendance.associate { (it.sessionKey to it.studentId) to AttendanceStatus.fromKey(it.status) }

    fun getTrafficLight(student: StudentEntity, ym: String = filters.selectedMonth): TrafficLightInfo {
        val pay = getPaymentMap()[ym to student.id]
        return StudioDomain.getTrafficLight(
            student = student,
            ym = ym,
            payment = pay,
            settings = settings,
            rooms = rooms,
            activities = activities
        )
    }

    fun getSessionsForDate(dateIso: String = filters.viewDate): List<ResolvedSession> {
        val overridesMap = snapshot.overrides.associate { it.sessionKey to (it.cancelled to it.hidden) }
        return StudioDomain.getSessionsForDate(
            dateIso = dateIso,
            templates = snapshot.templates,
            oneOffSessions = snapshot.oneOffSessions,
            overridesMap = overridesMap
        )
    }

    fun getSessionRoster(session: ResolvedSession): List<StudentEntity> {
        val fixedIds = if (session.templateId != null) {
            snapshot.enrollments.filter { it.templateId == session.templateId }.map { it.studentId }
        } else emptyList()
        val extraIds = snapshot.bookings.filter { it.sessionKey == session.key }.map { it.studentId }
        val excludedIds = snapshot.exclusions.filter { it.sessionKey == session.key }.map { it.studentId }.toSet()
        val orderedIds = (fixedIds + extraIds).distinct().filter { it !in excludedIds }
        val byId = students.associateBy { it.id }
        return orderedIds.mapNotNull { byId[it] }
    }

    fun fixedEnrollmentCount(studentId: String): Int =
        snapshot.enrollments.count { it.studentId == studentId }

    fun enrollmentCountForTemplate(templateId: String): Int =
        snapshot.enrollments.count { it.templateId == templateId }
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = StudioDatabase.getInstance(application).studioDao()
    private val repository = StudioRepository(dao)

    private val filterFlow = MutableStateFlow(FilterState())
    private val pinInitialized = MutableStateFlow(false)

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState

    private val _events = MutableSharedFlow<StudioUiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<StudioUiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            combine(repository.snapshotFlow, filterFlow) { snapshot, filters ->
                val effectiveFilters = if (!pinInitialized.value && snapshot.rooms.isNotEmpty()) {
                    pinInitialized.value = true
                    if (snapshot.settings.pinCode.isNotBlank()) {
                        val updated = filters.copy(configUnlocked = false)
                        filterFlow.value = updated
                        updated
                    } else filters
                } else filters

                StudioUiState(
                    isReady = snapshot.rooms.isNotEmpty() || snapshot.students.isNotEmpty(),
                    snapshot = snapshot,
                    filters = effectiveFilters
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    private fun uid(prefix: String = "id"): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(10)}"

    fun switchTab(tab: MainTab) = filterFlow.update { it.copy(activeTab = tab) }
    fun setViewDate(dateIso: String) = filterFlow.update { it.copy(viewDate = dateIso) }
    fun setRoomFilter(roomId: String) = filterFlow.update { it.copy(roomFilter = roomId) }
    fun setShiftFilter(shift: String) = filterFlow.update { it.copy(shiftFilter = shift) }

    fun setStudentSearch(q: String) = filterFlow.update { it.copy(studentSearch = q) }
    fun setStudentTraffic(code: String) = filterFlow.update { it.copy(studentTraffic = code) }
    fun setStudentPlan(plan: String) = filterFlow.update { it.copy(studentPlan = plan) }
    fun setStudentStatus(status: String) = filterFlow.update { it.copy(studentStatus = status) }

    fun setPaymentSearch(q: String) = filterFlow.update { it.copy(paymentSearch = q) }
    fun setPaymentTraffic(code: String) = filterFlow.update { it.copy(paymentTraffic = code) }

    fun shiftMonth(delta: Int) = filterFlow.update {
        it.copy(selectedMonth = StudioDomain.shiftMonthKey(it.selectedMonth, delta))
    }

    fun setExportFormat(format: ExportFormat) = filterFlow.update { it.copy(exportFormat = format) }

    fun openModal(modal: ActiveModal) = filterFlow.update { it.copy(activeModal = modal) }
    fun closeModal() = filterFlow.update { it.copy(activeModal = null) }

    fun setSimulatedDay(day: Int?) {
        val current = _uiState.value.settings
        viewModelScope.launch {
            repository.saveSettings(current.copy(simulatedDay = day))
        }
    }

    fun setAttendanceStatus(sessionKey: String, studentId: String, status: AttendanceStatus) {
        viewModelScope.launch {
            repository.setAttendance(sessionKey, studentId, status.key)
        }
    }

    fun bulkMarkPresent(session: ResolvedSession) {
        val ids = _uiState.value.getSessionRoster(session).map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.bulkSetAttendance(session.key, ids, AttendanceStatus.PRESENT.key)
            _events.tryEmit(StudioUiEvent.ShowToast("Asistencia actualizada para todo el turno"))
        }
    }

    fun togglePaymentQuick(studentId: String, ym: String) {
        val state = _uiState.value
        val st = state.students.firstOrNull { it.id == studentId } ?: return
        val cur = state.getPaymentMap()[ym to studentId]
        if (cur != null && cur.paid) {
            val fee = StudioDomain.getStudentFee(st, state.rooms, state.activities)
            viewModelScope.launch {
                repository.savePayment(
                    MonthlyPaymentEntity(
                        ym = ym,
                        studentId = studentId,
                        paid = false,
                        paidAmount = 0,
                        paidAt = "",
                        method = "",
                        amount = fee
                    )
                )
                _events.tryEmit(StudioUiEvent.ShowToast("Pago de ${st.name} marcado como pendiente"))
            }
        } else {
            openModal(ActiveModal.Payment(studentId))
        }
    }

    fun savePayment(studentId: String, received: Int, method: String, isPartial: Boolean) {
        val state = _uiState.value
        val st = state.students.firstOrNull { it.id == studentId } ?: return
        val ym = state.filters.selectedMonth
        val fee = StudioDomain.getStudentFee(st, state.rooms, state.activities)
        val prev = state.getPaymentMap()[ym to studentId]?.paidAmount ?: 0
        val totalPaid = prev + received
        val isFullyPaid = !isPartial && totalPaid >= fee

        viewModelScope.launch {
            repository.savePayment(
                MonthlyPaymentEntity(
                    ym = ym,
                    studentId = studentId,
                    paid = isFullyPaid,
                    paidAmount = totalPaid,
                    paidAt = StudioDomain.todayISO(),
                    method = method,
                    amount = fee
                )
            )
            closeModal()
            val msg = if (isFullyPaid) {
                "Pago completo registrado ($method)"
            } else {
                "Seña de ${StudioDomain.formatARS(received)} registrada ($method)"
            }
            _events.tryEmit(StudioUiEvent.ShowToast(msg))
        }
    }

    fun saveStudent(
        existingId: String?,
        name: String,
        phone: String,
        activityId: String,
        roomId: String,
        weeklyPlan: Int,
        isCustomPlan: Boolean,
        customDescription: String,
        customPrice: Int?,
        active: Boolean,
        notes: String = ""
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val existing = existingId?.let { id -> _uiState.value.students.firstOrNull { it.id == id } }
        val entity = StudentEntity(
            id = existing?.id ?: uid("st"),
            name = cleanName,
            phone = phone.trim(),
            activityId = activityId,
            roomId = roomId,
            weeklyPlan = weeklyPlan.coerceAtLeast(1),
            isCustomPlan = isCustomPlan,
            customDescription = customDescription.trim(),
            customPrice = if (isCustomPlan) customPrice?.takeIf { it > 0 } else null,
            active = active,
            notes = notes.ifBlank { existing?.notes ?: "" }
        )
        viewModelScope.launch {
            repository.saveStudent(entity)
            closeModal()
            _events.tryEmit(StudioUiEvent.ShowToast("Ficha de ${entity.name} guardada"))
        }
    }

    fun toggleStudentEnrollment(templateId: String, studentId: String, enroll: Boolean) {
        viewModelScope.launch {
            if (enroll) {
                repository.saveEnrollment(templateId, studentId)
            } else {
                repository.removeEnrollment(templateId, studentId)
            }
        }
    }

    fun saveRoom(
        existingId: String?,
        name: String,
        capacity: Int,
        defaultActivityId: String,
        price1x: Int,
        price2x: Int,
        price3x: Int,
        price4x: Int
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val entity = RoomEntity(
            id = existingId?.takeIf { it.isNotBlank() } ?: uid("room"),
            name = cleanName,
            capacity = capacity.coerceIn(1, 99),
            defaultActivityId = defaultActivityId,
            active = true,
            price1x = price1x.coerceAtLeast(0),
            price2x = price2x.coerceAtLeast(0),
            price3x = price3x.coerceAtLeast(0),
            price4x = price4x.coerceAtLeast(0)
        )
        viewModelScope.launch {
            repository.saveRoom(entity)
            closeModal()
            _events.tryEmit(StudioUiEvent.ShowToast("Sala y precios actualizados"))
        }
    }

    fun saveActivity(existingId: String?, name: String, maxWeekly: Int) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val entity = ActivityEntity(
            id = existingId?.takeIf { it.isNotBlank() } ?: uid("act"),
            name = cleanName,
            maxWeekly = maxWeekly.coerceIn(1, 6),
            active = true
        )
        viewModelScope.launch {
            repository.saveActivity(entity)
            closeModal()
            _events.tryEmit(StudioUiEvent.ShowToast("Actividad guardada"))
        }
    }

    fun savePreset(title: String, price: Int) {
        val clean = title.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.savePreset(
                CustomPresetEntity(
                    id = uid("cp"),
                    title = clean,
                    price = price.coerceAtLeast(0)
                )
            )
            closeModal()
            _events.tryEmit(StudioUiEvent.ShowToast("Combo agregado"))
        }
    }

    fun deletePreset(id: String) {
        viewModelScope.launch {
            repository.deletePreset(id)
            _events.tryEmit(StudioUiEvent.ShowToast("Combo quitado"))
        }
    }

    fun saveBooking(sessionKey: String, studentId: String) {
        val state = _uiState.value
        val st = state.students.firstOrNull { it.id == studentId } ?: return
        val act = state.getActivity(st.activityId)
        val maxAct = act?.maxWeekly ?: 3
        val fixedCount = state.fixedEnrollmentCount(studentId)
        val limit = if (st.isCustomPlan) maxAct else minOf(maxAct, st.weeklyPlan.coerceAtLeast(1))
        if (fixedCount >= limit) {
            _events.tryEmit(
                StudioUiEvent.ShowToast("⚠ ${st.name} ya alcanzó su tope de ${limit}x/semana (${act?.name ?: "Actividad"})")
            )
            return
        }
        viewModelScope.launch {
            repository.saveBooking(sessionKey, studentId)
            closeModal()
            _events.tryEmit(StudioUiEvent.ShowToast("Alumno agregado al turno"))
        }
    }

    fun saveSchedule(
        isOneOff: Boolean,
        dateIso: String,
        day: String,
        time: String,
        roomId: String,
        activityId: String
    ) {
        val cleanTime = time.trim().ifBlank { "18:00" }
        viewModelScope.launch {
            if (isOneOff) {
                repository.saveOneOffSession(
                    OneOffSessionEntity(
                        id = uid("sess"),
                        date = dateIso,
                        time = cleanTime,
                        duration = 60,
                        roomId = roomId,
                        activityId = activityId,
                        teacherId = "t_laura"
                    )
                )
            } else {
                repository.saveTemplate(
                    ScheduleTemplateEntity(
                        id = uid("tpl"),
                        day = if (day in DAYS_ES) day else DAYS_ES.first(),
                        time = cleanTime,
                        duration = 60,
                        roomId = roomId,
                        activityId = activityId,
                        teacherId = "t_laura",
                        active = true
                    )
                )
            }
            closeModal()
            _events.tryEmit(StudioUiEvent.ShowToast("Horario creado"))
        }
    }

    fun toggleTemplateActive(templateId: String, currentlyActive: Boolean) {
        viewModelScope.launch {
            repository.setTemplateActive(templateId, !currentlyActive)
        }
    }

    fun saveStudioSettings(
        studio: String,
        lauraPhone: String,
        dueDay: Int,
        warningHours: Int,
        pinCode: String
    ) {
        val cur = _uiState.value.settings
        val updated = cur.copy(
            studio = studio.trim().ifBlank { "Pilates Saavedra" },
            lauraPhone = lauraPhone.trim(),
            dueDay = dueDay.coerceIn(1, 28),
            warningHours = warningHours.coerceIn(1, 168),
            pinCode = pinCode.trim()
        )
        viewModelScope.launch {
            repository.saveSettings(updated)
            closeModal()
            _events.tryEmit(StudioUiEvent.ShowToast("Ajustes guardados"))
        }
    }

    fun unlockConfig(pinInput: String) {
        if (pinInput == _uiState.value.settings.pinCode) {
            filterFlow.update { it.copy(configUnlocked = true) }
        } else {
            _events.tryEmit(StudioUiEvent.ShowToast("PIN incorrecto"))
        }
    }

    fun lockConfig() {
        if (_uiState.value.settings.pinCode.isNotBlank()) {
            filterFlow.update { it.copy(configUnlocked = false) }
        }
    }

    fun sendWhatsAppStudent(studentId: String) {
        val state = _uiState.value
        val st = state.students.firstOrNull { it.id == studentId } ?: return
        val tl = state.getTrafficLight(st, state.filters.selectedMonth)
        val msg = StudioDomain.buildWhatsAppMessage(st, state.filters.selectedMonth, tl, state.settings)
        val cleanPhone = st.phone.replace(Regex("[^\\d]"), "")
        _events.tryEmit(
            StudioUiEvent.OpenWhatsApp(
                phone = cleanPhone.ifBlank { null },
                message = msg,
                toastMessage = "Mensaje preparado para ${st.name}"
            )
        )
    }

    fun sendWhatsAppLaura() {
        val state = _uiState.value
        val sessions = state.getSessionsForDate(state.filters.viewDate)
        val ym = StudioDomain.monthKeyOf(state.filters.viewDate)
        val rosters = sessions.associate { it.key to state.getSessionRoster(it) }
        val trafficLights = state.students.associate { it.id to state.getTrafficLight(it, ym) }
        val msg = StudioDomain.buildLauraReportText(
            viewDate = state.filters.viewDate,
            sessions = sessions,
            rosters = rosters,
            attendanceMap = state.getAttendanceMap(),
            trafficLights = trafficLights,
            rooms = state.rooms,
            settings = state.settings
        )
        val phone = state.settings.lauraPhone.replace(Regex("[^\\d]"), "")
        _events.tryEmit(
            StudioUiEvent.OpenWhatsApp(
                phone = phone.ifBlank { null },
                message = msg,
                toastMessage = "Reporte diario listo para Laura"
            )
        )
    }

    fun copyDailyText() {
        val state = _uiState.value
        val sessions = state.getSessionsForDate(state.filters.viewDate)
        val rosters = sessions.associate { it.key to state.getSessionRoster(it) }
        val text = StudioDomain.buildDailyCopyText(
            sessions = sessions,
            rosters = rosters,
            attendanceMap = state.getAttendanceMap(),
            rooms = state.rooms
        ).ifBlank { "Sin clases programadas para ${state.filters.viewDate}" }
        _events.tryEmit(StudioUiEvent.CopyToClipboard(text, "Reporte copiado al portapapeles"))
    }

    fun runExport() {
        val state = _uiState.value
        val ym = state.filters.selectedMonth
        val activeStudents = state.students.filter { it.active }.sortedBy { it.name }
        var collected = 0
        var pending = 0
        var paidCount = 0
        val rows = activeStudents.map { st ->
            val tl = state.getTrafficLight(st, ym)
            if (tl.code == TrafficLightCode.GREEN) {
                collected += tl.amount
                paidCount++
            } else {
                pending += tl.amount
            }
            PaymentExportRow(
                name = st.name,
                phone = st.phone,
                planLabel = StudioDomain.getStudentPlanLabel(st, state.activities),
                amount = tl.amount,
                statusLabel = tl.label,
                trafficCode = tl.code
            )
        }

        if (state.filters.exportFormat == ExportFormat.PDF) {
            _events.tryEmit(
                StudioUiEvent.ExportPdf(
                    monthKey = ym,
                    studioName = state.settings.studio,
                    rows = rows,
                    collected = collected,
                    pending = pending,
                    paidCount = paidCount,
                    totalCount = activeStudents.size
                )
            )
        } else {
            val header = listOf("Alumno", "Teléfono", "Plan / Descripción", "Cuota ($)", "Estado Semáforo")
            val csvLines = buildList {
                add(header.joinToString(",") { csvCell(it) })
                rows.forEach { r ->
                    add(
                        listOf(r.name, r.phone, r.planLabel, r.amount.toString(), r.statusLabel)
                            .joinToString(",") { csvCell(it) }
                    )
                }
            }
            val csvContent = "\uFEFF" + csvLines.joinToString("\n")
            _events.tryEmit(StudioUiEvent.ExportCsv("reporte-pagos-$ym.csv", csvContent))
        }
    }

    private fun csvCell(v: String): String = "\"" + v.replace("\"", "\"\"") + "\""

    fun exportBackupJson() {
        val json = repository.serializeBackupJson(_uiState.value.snapshot)
        val fileName = "respaldo-admin-actividades-${StudioDomain.todayISO()}.json"
        _events.tryEmit(StudioUiEvent.ExportJson(fileName, json))
    }

    fun importBackupJson(jsonText: String) {
        viewModelScope.launch {
            val ok = repository.restoreFromBackupJson(jsonText)
            _events.tryEmit(
                StudioUiEvent.ShowToast(
                    if (ok) "Respaldo JSON restaurado correctamente" else "Archivo JSON inválido"
                )
            )
        }
    }
}
