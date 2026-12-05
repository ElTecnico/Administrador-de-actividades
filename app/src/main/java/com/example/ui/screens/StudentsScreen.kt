package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.domain.StudioDomain
import com.example.domain.TrafficLightCode
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.KpiCard
import com.example.ui.components.StudioCard
import com.example.ui.components.TrafficLightBadge
import com.example.ui.components.TrafficLightDot
import com.example.ui.state.ActiveModal
import com.example.ui.state.StudioUiState
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberText
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BorderOutline
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryTint
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun StudentsScreen(
    state: StudioUiState,
    isWide: Boolean,
    onSetSimulatedDay: (Int?) -> Unit,
    onSetSearch: (String) -> Unit,
    onSetTrafficFilter: (String) -> Unit,
    onSetPlanFilter: (String) -> Unit,
    onSetStatusFilter: (String) -> Unit,
    onOpenModal: (ActiveModal) -> Unit,
    onTogglePaymentQuick: (String, String) -> Unit,
    onSendWhatsAppStudent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ym = state.filters.selectedMonth
    val monthPretty = StudioDomain.prettyMonth(ym)

    val counts = remember(state.snapshot, ym) {
        var g = 0
        var y = 0
        var r = 0
        var p = 0
        state.students.filter { it.active }.forEach { st ->
            when (state.getTrafficLight(st, ym).code) {
                TrafficLightCode.GREEN -> g++
                TrafficLightCode.YELLOW -> y++
                TrafficLightCode.RED -> r++
                TrafficLightCode.PENDING_EARLY -> p++
            }
        }
        listOf(g, y, r, p)
    }

    val filtered = remember(state.snapshot, state.filters) {
        val searchNorm = StudioDomain.normalizeEs(state.filters.studentSearch)
        state.students.filter { st ->
            if (state.filters.studentStatus == "active" && !st.active) return@filter false
            if (state.filters.studentStatus == "inactive" && st.active) return@filter false

            if (searchNorm.isNotEmpty()) {
                val hay = StudioDomain.normalizeEs("${st.name} ${st.customDescription} ${st.phone}")
                if (!hay.contains(searchNorm)) return@filter false
            }

            val tl = state.getTrafficLight(st, ym)
            val codeStr = when (tl.code) {
                TrafficLightCode.GREEN -> "green"
                TrafficLightCode.YELLOW -> "yellow"
                TrafficLightCode.RED -> "red"
                TrafficLightCode.PENDING_EARLY -> "pending_early"
            }
            if (state.filters.studentTraffic != "all" && codeStr != state.filters.studentTraffic) {
                return@filter false
            }

            when (state.filters.studentPlan) {
                "custom" -> if (!st.isCustomPlan) return@filter false
                "1", "2", "3" -> if (st.isCustomPlan || st.weeklyPlan.toString() != state.filters.studentPlan) return@filter false
            }
            true
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Header + Day Simulator + Add Student
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text(
                        text = "Alumnos y Semáforo de Pagos",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Filtrá por estado de cuota, plan o combo personalizado y enviá WhatsApp directo según su estado.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureSurface,
                        border = BorderStroke(1.dp, BorderOutline)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(4.dp)
                        ) {
                            Text(
                                text = "Simular día:",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            SimDayChip(
                                label = "Hoy",
                                selected = state.settings.simulatedDay == null,
                                activeColor = EmeraldPrimary,
                                onClick = { onSetSimulatedDay(null) },
                                testTag = "sim_day_today"
                            )
                            SimDayChip(
                                label = "Día 9 (🟡)",
                                selected = state.settings.simulatedDay == 9,
                                activeColor = AmberWarn,
                                onClick = { onSetSimulatedDay(9) },
                                testTag = "sim_day_9"
                            )
                            SimDayChip(
                                label = "Día 12 (🔴)",
                                selected = state.settings.simulatedDay == 12,
                                activeColor = ErrorRed,
                                onClick = { onSetSimulatedDay(12) },
                                testTag = "sim_day_12"
                            )
                        }
                    }

                    Button(
                        onClick = { onOpenModal(ActiveModal.Student(null)) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("students_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = "Agregar alumno",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Agregar alumno", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Traffic light summary cards
        item {
            if (isWide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiCard(
                        title = "Pagó (Verde)",
                        value = counts[0].toString(),
                        valueColor = EmeraldPrimary,
                        trailingDotColor = SuccessGreen,
                        onClick = { onSetTrafficFilter(if (state.filters.studentTraffic == "green") "all" else "green") },
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Por vencer ≤40h (Amarillo)",
                        value = counts[1].toString(),
                        valueColor = AmberText,
                        trailingDotColor = AmberWarn,
                        onClick = { onSetTrafficFilter(if (state.filters.studentTraffic == "yellow") "all" else "yellow") },
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Vencido (Rojo)",
                        value = counts[2].toString(),
                        valueColor = ErrorRed,
                        trailingDotColor = ErrorRed,
                        onClick = { onSetTrafficFilter(if (state.filters.studentTraffic == "red") "all" else "red") },
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Pendiente temprano",
                        value = counts[3].toString(),
                        trailingDotColor = AmberLight,
                        onClick = { onSetTrafficFilter(if (state.filters.studentTraffic == "pending_early") "all" else "pending_early") },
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
                            title = "Pagó (Verde)",
                            value = counts[0].toString(),
                            valueColor = EmeraldPrimary,
                            trailingDotColor = SuccessGreen,
                            onClick = { onSetTrafficFilter(if (state.filters.studentTraffic == "green") "all" else "green") },
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "Por vencer ≤40h",
                            value = counts[1].toString(),
                            valueColor = AmberText,
                            trailingDotColor = AmberWarn,
                            onClick = { onSetTrafficFilter(if (state.filters.studentTraffic == "yellow") "all" else "yellow") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KpiCard(
                            title = "Vencido (Rojo)",
                            value = counts[2].toString(),
                            valueColor = ErrorRed,
                            trailingDotColor = ErrorRed,
                            onClick = { onSetTrafficFilter(if (state.filters.studentTraffic == "red") "all" else "red") },
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "Pendiente temprano",
                            value = counts[3].toString(),
                            trailingDotColor = AmberLight,
                            onClick = { onSetTrafficFilter(if (state.filters.studentTraffic == "pending_early") "all" else "pending_early") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Filters Toolbar
        item {
            StudioCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    OutlinedTextField(
                        value = state.filters.studentSearch,
                        onValueChange = onSetSearch,
                        placeholder = { Text("Buscar por nombre, combo o teléfono...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Buscar",
                                tint = TextMuted
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = BorderOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("students_search_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterDropdownBox(
                            label = "Semáforo ($monthPretty)",
                            currentLabel = when (state.filters.studentTraffic) {
                                "green" -> "🟢 Pagó"
                                "yellow" -> "🟡 Faltan ≤40 hs"
                                "red" -> "🔴 Vencido"
                                "pending_early" -> "⚪ Pendiente"
                                else -> "Todos los estados"
                            },
                            options = listOf(
                                "all" to "Todos los estados",
                                "green" to "🟢 Pagó",
                                "yellow" to "🟡 Faltan ≤40 hs (por vencer)",
                                "red" to "🔴 Vencido y no pagó",
                                "pending_early" to "⚪ Pendiente antes del vencimiento"
                            ),
                            onSelect = onSetTrafficFilter,
                            modifier = Modifier.weight(1f)
                        )

                        FilterDropdownBox(
                            label = "Plan / Frecuencia",
                            currentLabel = when (state.filters.studentPlan) {
                                "1" -> "1 x semana"
                                "2" -> "2 x semana"
                                "3" -> "3 x semana"
                                "custom" -> "Combos / Especial"
                                else -> "Todos los planes"
                            },
                            options = listOf(
                                "all" to "Todos los planes",
                                "1" to "1 x semana",
                                "2" to "2 x semana",
                                "3" to "3 x semana",
                                "custom" to "Personalizados / Combos"
                            ),
                            onSelect = onSetPlanFilter,
                            modifier = Modifier.weight(1f)
                        )

                        FilterDropdownBox(
                            label = "Estado ficha",
                            currentLabel = when (state.filters.studentStatus) {
                                "inactive" -> "Inactivos"
                                "all" -> "Todos"
                                else -> "Activos"
                            },
                            options = listOf(
                                "active" to "Solo activos",
                                "inactive" to "Archivados / Inactivos",
                                "all" to "Todos"
                            ),
                            onSelect = onSetStatusFilter,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Student list
        if (filtered.isEmpty()) {
            item {
                EmptyStateBox("No hay alumnos que coincidan con los filtros seleccionados.")
            }
        } else {
            items(filtered, key = { it.id }) { st ->
                val tl = state.getTrafficLight(st, ym)
                val fee = StudioDomain.getStudentFee(st, state.rooms, state.activities)
                val turnCount = state.fixedEnrollmentCount(st.id)
                val roomName = state.getRoom(st.roomId)?.name ?: "Sala"
                val planLabel = StudioDomain.getStudentPlanLabel(st, state.activities)
                val waLabel = when (tl.code) {
                    TrafficLightCode.GREEN -> "Confirmar pago"
                    TrafficLightCode.RED -> "Avisar deuda"
                    else -> "Recordar venc."
                }

                StudioCard(modifier = Modifier.testTag("student_card_${st.id}")) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                TrafficLightDot(code = tl.code, size = 12.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = st.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$turnCount turnos fijos · ${st.phone.ifBlank { "Sin teléfono" }}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextMuted
                                    )
                                }
                            }

                            Text(
                                text = StudioDomain.formatARS(fee),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = planLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = roomName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                TrafficLightBadge(
                                    info = tl,
                                    showDot = true,
                                    onClick = { onTogglePaymentQuick(st.id, ym) },
                                    testTag = "student_pay_badge_${st.id}"
                                )
                                Text(
                                    text = tl.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = BorderSubtle, thickness = 1.dp)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldPrimaryTint,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSendWhatsAppStudent(st.id) }
                                    .testTag("student_whatsapp_${st.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Chat,
                                        contentDescription = waLabel,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = waLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = EmeraldPrimary,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SurfaceContainer,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 84.dp, minHeight = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenModal(ActiveModal.Student(st.id)) }
                                    .testTag("student_edit_${st.id}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "Ficha",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimDayChip(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) activeColor else Color.Transparent,
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) Color.White else TextSecondary
            )
        }
    }
}

@Composable
private fun FilterDropdownBox(
    label: String,
    currentLabel: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Box {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = PureSurface,
                border = BorderStroke(1.dp, BorderOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = currentLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = label,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { (key, title) ->
                    DropdownMenuItem(
                        text = { Text(title) },
                        onClick = {
                            onSelect(key)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
