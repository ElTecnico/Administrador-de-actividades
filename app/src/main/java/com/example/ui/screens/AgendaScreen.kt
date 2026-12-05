package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.StudentEntity
import com.example.domain.AttendanceStatus
import com.example.domain.ResolvedSession
import com.example.domain.StudioDomain
import com.example.domain.TrafficLightCode
import com.example.domain.TrafficLightInfo
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.KpiCard
import com.example.ui.components.StudioCard
import com.example.ui.components.TrafficLightBadge
import com.example.ui.components.TrafficLightDot
import com.example.ui.state.ActiveModal
import com.example.ui.state.MainTab
import com.example.ui.state.StudioUiState
import com.example.ui.theme.AmberBg
import com.example.ui.theme.AmberText
import com.example.ui.theme.BorderOutline
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryTint
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorTint
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceDim
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.TealSecondaryTint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaScreen(
    state: StudioUiState,
    isWide: Boolean,
    onSetViewDate: (String) -> Unit,
    onSetRoomFilter: (String) -> Unit,
    onSetShiftFilter: (String) -> Unit,
    onOpenModal: (ActiveModal) -> Unit,
    onSwitchTab: (MainTab) -> Unit,
    onCopyDailyText: () -> Unit,
    onSendWhatsAppLaura: () -> Unit,
    onBulkMarkPresent: (ResolvedSession) -> Unit,
    onSetAttendance: (String, String, AttendanceStatus) -> Unit,
    onTogglePaymentQuick: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewDate = state.filters.viewDate
    val dayLabel = StudioDomain.dayOf(viewDate)
    val ym = StudioDomain.monthKeyOf(viewDate)

    val allSessions = remember(state.snapshot, viewDate) {
        state.getSessionsForDate(viewDate)
    }
    val filteredSessions = remember(allSessions, state.filters.roomFilter, state.filters.shiftFilter) {
        allSessions.filter { s ->
            if (state.filters.roomFilter.isNotBlank() && s.roomId != state.filters.roomFilter) return@filter false
            val afternoon = StudioDomain.isAfternoon(s.time)
            if (state.filters.shiftFilter == "Mañana" && afternoon) return@filter false
            if (state.filters.shiftFilter == "Tarde" && !afternoon) return@filter false
            true
        }
    }

    val attendanceMap = remember(state.snapshot.attendance) { state.getAttendanceMap() }

    val activeSessions = filteredSessions.filter { !it.cancelled }
    var totalCap = 0
    var totalOcc = 0
    var totalPresent = 0
    var totalPaid = 0

    for (s in activeSessions) {
        val cap = state.getRoom(s.roomId)?.capacity ?: 7
        val roster = state.getSessionRoster(s)
        totalCap += cap
        totalOcc += roster.size
        for (st in roster) {
            val att = attendanceMap[s.key to st.id] ?: AttendanceStatus.PENDING
            if (att == AttendanceStatus.PRESENT || att == AttendanceStatus.RECOVERY) totalPresent++
            if (state.getTrafficLight(st, ym).code == TrafficLightCode.GREEN) totalPaid++
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val initialMillis = remember(viewDate) {
            val parts = viewDate.split("-")
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            if (parts.size == 3) {
                val y = parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR)
                val m = (parts[1].toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
                val d = parts[2].toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
                cal.set(y, m, d, 0, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = millis
                            }
                            val iso = "%04d-%02d-%02d".format(
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH) + 1,
                                cal.get(Calendar.DAY_OF_MONTH)
                            )
                            onSetViewDate(iso)
                        }
                        showDatePicker = false
                    }
                ) { Text("Seleccionar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val weekDays = remember(viewDate) { StudioDomain.weekDatesFor(viewDate) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Section Header & Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text(
                        text = "Agenda y Asistencia · $dayLabel",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Turnos de mañana y tarde (Lun–Jue) con semáforo de cuota en vivo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    OutlinedButton(
                        onClick = onCopyDailyText,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderOutline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PureSurface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("copy_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copiar reporte",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Copiar reporte", style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = onSendWhatsAppLaura,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("send_laura_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar a Laura",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Enviar a Laura", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Week Day Selector
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(weekDays) { (dName, iso) ->
                    val isSel = iso == viewDate
                    val hasAfternoon = dName in listOf("Lunes", "Martes", "Miércoles", "Jueves")
                    val shortDate = if (iso.length >= 10) "${iso.substring(8, 10)}/${iso.substring(5, 7)}" else iso
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) EmeraldPrimary else PureSurface,
                        border = BorderStroke(1.dp, if (isSel) EmeraldPrimary else BorderOutline),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSetViewDate(iso) }
                            .testTag("week_day_${StudioDomain.normalizeEs(dName)}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = dName,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$shortDate ${if (hasAfternoon) "· M/T" else "· M"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (isSel) Color.White.copy(alpha = 0.85f) else TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Filters & Date Card
        item {
            StudioCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Exact Date
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Fecha exacta",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PureSurface,
                                border = BorderStroke(1.dp, BorderOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showDatePicker = true }
                                    .testTag("agenda_date_picker_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = viewDate,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.CalendarMonth,
                                        contentDescription = "Cambiar fecha",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Room filter dropdown
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sala",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            var roomExpanded by remember { mutableStateOf(false) }
                            val selectedRoomLabel = if (state.filters.roomFilter.isBlank()) {
                                "Todas las salas"
                            } else {
                                state.rooms.firstOrNull { it.id == state.filters.roomFilter }?.name ?: "Todas"
                            }
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = PureSurface,
                                    border = BorderStroke(1.dp, BorderOutline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { roomExpanded = true }
                                        .testTag("agenda_room_filter")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = selectedRoomLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ArrowDropDown,
                                            contentDescription = "Filtrar sala",
                                            tint = TextSecondary
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = roomExpanded,
                                    onDismissRequest = { roomExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Todas las salas") },
                                        onClick = {
                                            onSetRoomFilter("")
                                            roomExpanded = false
                                        }
                                    )
                                    state.rooms.forEach { r ->
                                        DropdownMenuItem(
                                            text = { Text("${r.name} (${r.capacity} cupos)") },
                                            onClick = {
                                                onSetRoomFilter(r.id)
                                                roomExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Shift Filter
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Turno",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            var shiftExpanded by remember { mutableStateOf(false) }
                            val shiftLabel = when (state.filters.shiftFilter) {
                                "Mañana" -> "Solo Mañana"
                                "Tarde" -> "Solo Tarde (Lun–Jue)"
                                else -> "Mañana y Tarde"
                            }
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = PureSurface,
                                    border = BorderStroke(1.dp, BorderOutline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { shiftExpanded = true }
                                        .testTag("agenda_shift_filter")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = shiftLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ArrowDropDown,
                                            contentDescription = "Filtrar turno",
                                            tint = TextSecondary
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = shiftExpanded,
                                    onDismissRequest = { shiftExpanded = false }
                                ) {
                                    listOf(
                                        "" to "Mañana y Tarde",
                                        "Mañana" to "Solo Mañana",
                                        "Tarde" to "Solo Tarde (Lun–Jue)"
                                    ).forEach { (key, lbl) ->
                                        DropdownMenuItem(
                                            text = { Text(lbl) },
                                            onClick = {
                                                onSetShiftFilter(key)
                                                shiftExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Extra class CTA
                        Button(
                            onClick = { onOpenModal(ActiveModal.Schedule(isOneOff = true)) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TealSecondary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("add_one_off_session_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddCircle,
                                contentDescription = "Clase extraordinaria",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Clase extra",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // KPIs
        item {
            if (isWide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiCard(
                        title = "Clases del día",
                        value = activeSessions.size.toString(),
                        valueColor = EmeraldPrimary,
                        testTag = "kpi_classes_count",
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Cupos ocupados",
                        value = totalOcc.toString(),
                        valueSuffix = "/ $totalCap",
                        testTag = "kpi_occupancy",
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Presentes hoy",
                        value = totalPresent.toString(),
                        valueColor = EmeraldPrimary,
                        testTag = "kpi_present",
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Cuotas al día",
                        value = totalPaid.toString(),
                        valueSuffix = "/ $totalOcc",
                        valueColor = SuccessGreen,
                        onClick = { onSwitchTab(MainTab.PAYMENTS) },
                        testTag = "kpi_paid",
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KpiCard(
                            title = "Clases del día",
                            value = activeSessions.size.toString(),
                            valueColor = EmeraldPrimary,
                            testTag = "kpi_classes_count",
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "Cupos ocupados",
                            value = totalOcc.toString(),
                            valueSuffix = "/ $totalCap",
                            testTag = "kpi_occupancy",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KpiCard(
                            title = "Presentes hoy",
                            value = totalPresent.toString(),
                            valueColor = EmeraldPrimary,
                            testTag = "kpi_present",
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "Cuotas al día",
                            value = totalPaid.toString(),
                            valueSuffix = "/ $totalOcc",
                            valueColor = SuccessGreen,
                            onClick = { onSwitchTab(MainTab.PAYMENTS) },
                            testTag = "kpi_paid",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Empty State or Class Cards
        if (filteredSessions.isEmpty()) {
            item {
                EmptyStateBox(
                    message = "No hay clases programadas para este filtro o fecha. Podés crear una clase extraordinaria o configurar horarios semanales."
                )
            }
        } else if (isWide) {
            val pairs = filteredSessions.chunked(2)
            items(pairs) { rowSessions ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowSessions.forEach { session ->
                        Box(modifier = Modifier.weight(1f)) {
                            SessionCard(
                                session = session,
                                state = state,
                                ym = ym,
                                attendanceMap = attendanceMap,
                                onBulkMarkPresent = { onBulkMarkPresent(session) },
                                onOpenAddBooking = { onOpenModal(ActiveModal.AddBooking(session.key)) },
                                onOpenStudent = { id -> onOpenModal(ActiveModal.Student(id)) },
                                onSetAttendance = onSetAttendance,
                                onTogglePaymentQuick = onTogglePaymentQuick
                            )
                        }
                    }
                    if (rowSessions.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(filteredSessions, key = { it.key }) { session ->
                SessionCard(
                    session = session,
                    state = state,
                    ym = ym,
                    attendanceMap = attendanceMap,
                    onBulkMarkPresent = { onBulkMarkPresent(session) },
                    onOpenAddBooking = { onOpenModal(ActiveModal.AddBooking(session.key)) },
                    onOpenStudent = { id -> onOpenModal(ActiveModal.Student(id)) },
                    onSetAttendance = onSetAttendance,
                    onTogglePaymentQuick = onTogglePaymentQuick
                )
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: ResolvedSession,
    state: StudioUiState,
    ym: String,
    attendanceMap: Map<Pair<String, String>, AttendanceStatus>,
    onBulkMarkPresent: () -> Unit,
    onOpenAddBooking: () -> Unit,
    onOpenStudent: (String) -> Unit,
    onSetAttendance: (String, String, AttendanceStatus) -> Unit,
    onTogglePaymentQuick: (String, String) -> Unit
) {
    val room = state.getRoom(session.roomId)
    val act = state.getActivity(session.activityId)
    val teacherName = state.getTeacherName(session.teacherId)
    val cap = room?.capacity ?: 7
    val roster = state.getSessionRoster(session)
    val occ = roster.size
    val progress = (occ.toFloat() / cap.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val isAfternoon = StudioDomain.isAfternoon(session.time)

    val capBg = when {
        occ > cap -> ErrorTint
        occ == cap -> AmberBg
        else -> SurfaceContainer
    }
    val capFg = when {
        occ > cap -> ErrorRed
        occ == cap -> AmberText
        else -> TextSecondary
    }

    StudioCard(
        modifier = Modifier.testTag("session_card_${session.key}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            // Card Header
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "${session.time} hs",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (isAfternoon) TealSecondaryTint else EmeraldPrimaryTint
                        ) {
                            Text(
                                text = if (isAfternoon) "Tarde" else "Mañana",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isAfternoon) TealSecondary else EmeraldPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = capBg
                        ) {
                            Text(
                                text = "$occ/$cap cupos",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = capFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${act?.name ?: "Actividad"} · ${room?.name ?: "Sala"} · $teacherName",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SurfaceContainer,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onBulkMarkPresent)
                            .testTag("bulk_present_${session.key}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Todos",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val canAdd = occ < cap
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (canAdd) EmeraldPrimary else EmeraldPrimary.copy(alpha = 0.4f),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canAdd, onClick = onOpenAddBooking)
                            .testTag("add_booking_${session.key}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "+ Cupo",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Progress Bar
            LinearProgressIndicator(
                progress = { progress },
                color = if (occ > cap) ErrorRed else EmeraldPrimary,
                trackColor = SurfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
            )

            // Roster
            if (roster.isEmpty()) {
                Text(
                    text = "Sin alumnos anotados en este turno.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column {
                    roster.forEachIndexed { index, st ->
                        if (index > 0) {
                            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                        }
                        val attStatus = attendanceMap[session.key to st.id] ?: AttendanceStatus.PENDING
                        val tl = state.getTrafficLight(st, ym)
                        RosterStudentRow(
                            student = st,
                            attendanceStatus = attStatus,
                            trafficLight = tl,
                            onStudentClick = { onOpenStudent(st.id) },
                            onAttendanceChange = { newStatus -> onSetAttendance(session.key, st.id, newStatus) },
                            onPaymentBadgeClick = { onTogglePaymentQuick(st.id, ym) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RosterStudentRow(
    student: StudentEntity,
    attendanceStatus: AttendanceStatus,
    trafficLight: TrafficLightInfo,
    onStudentClick: () -> Unit,
    onAttendanceChange: (AttendanceStatus) -> Unit,
    onPaymentBadgeClick: () -> Unit
) {
    var attExpanded by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 40.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onStudentClick)
                .padding(end = 6.dp)
        ) {
            TrafficLightDot(code = trafficLight.code, size = 10.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = student.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (student.isCustomPlan) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = TealSecondaryTint
                ) {
                    Text(
                        text = "Combo",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = TealSecondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceDim,
                    border = BorderStroke(1.dp, BorderOutline),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { attExpanded = true }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = attendanceStatus.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = "Estado de asistencia",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = attExpanded,
                    onDismissRequest = { attExpanded = false }
                ) {
                    AttendanceStatus.entries.forEach { stOption ->
                        DropdownMenuItem(
                            text = { Text(stOption.label) },
                            onClick = {
                                onAttendanceChange(stOption)
                                attExpanded = false
                            }
                        )
                    }
                }
            }

            TrafficLightBadge(
                info = trafficLight,
                onClick = onPaymentBadgeClick,
                testTag = "roster_pay_badge_${student.id}"
            )
        }
    }
}
