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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.StudentEntity
import com.example.domain.StudioDomain
import com.example.domain.TrafficLightCode
import com.example.domain.TrafficLightInfo
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.StudioCard
import com.example.ui.components.TrafficLightBadge
import com.example.ui.components.TrafficLightDot
import com.example.ui.state.MainTab
import com.example.ui.state.StudioUiState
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

private data class PaymentRowModel(
    val student: StudentEntity,
    val trafficLight: TrafficLightInfo,
    val fee: Int
)

@Composable
fun PaymentsScreen(
    state: StudioUiState,
    isWide: Boolean,
    onShiftMonth: (Int) -> Unit,
    onSwitchTab: (MainTab) -> Unit,
    onSetPaymentSearch: (String) -> Unit,
    onSetPaymentTraffic: (String) -> Unit,
    onTogglePaymentQuick: (String, String) -> Unit,
    onSendWhatsAppStudent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ym = state.filters.selectedMonth
    val monthPretty = StudioDomain.prettyMonth(ym)

    val summary = remember(state.snapshot, ym) {
        val activeStudents = state.students.filter { it.active }.sortedBy { it.name }
        var collected = 0
        var pendingTotal = 0
        var paidCount = 0
        var warnCount = 0
        var overdueCount = 0
        val rows = activeStudents.map { st ->
            val tl = state.getTrafficLight(st, ym)
            val fee = tl.amount
            if (tl.code == TrafficLightCode.GREEN) {
                collected += fee
                paidCount++
            } else {
                pendingTotal += fee
                if (tl.code == TrafficLightCode.YELLOW) warnCount++
                if (tl.code == TrafficLightCode.RED) overdueCount++
            }
            PaymentRowModel(st, tl, fee)
        }
        val expected = collected + pendingTotal
        val pct = if (expected > 0) ((collected.toFloat() / expected.toFloat()) * 100f).toInt() else 0
        Triple(rows, listOf(collected, pendingTotal, expected, paidCount, warnCount, overdueCount, activeStudents.size, pct), pct)
    }

    val allRows = summary.first
    val stats = summary.second
    val collected = stats[0]
    val pendingTotal = stats[1]
    val totalExpected = stats[2]
    val paidCount = stats[3]
    val warnCount = stats[4]
    val overdueCount = stats[5]
    val activeCount = stats[6]
    val pct = stats[7]

    val filteredRows = remember(allRows, state.filters.paymentTraffic, state.filters.paymentSearch) {
        val q = StudioDomain.normalizeEs(state.filters.paymentSearch)
        allRows.filter { row ->
            val codeKey = when (row.trafficLight.code) {
                TrafficLightCode.GREEN -> "green"
                TrafficLightCode.YELLOW -> "yellow"
                TrafficLightCode.RED -> "red"
                TrafficLightCode.PENDING_EARLY -> "pending_early"
            }
            if (state.filters.paymentTraffic != "all" && codeKey != state.filters.paymentTraffic) return@filter false
            if (q.isNotEmpty() && !StudioDomain.normalizeEs(row.student.name).contains(q)) return@filter false
            true
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Header + Month Switcher
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text(
                        text = "Informe de Pagos · $monthPretty",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Control financiero mensual con vencimiento el día ${state.settings.dueDay} y alertas de ${state.settings.warningHours} hs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureSurface,
                        border = BorderStroke(1.dp, BorderOutline),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onShiftMonth(-1) }
                            .testTag("payments_prev_month")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ChevronLeft,
                                contentDescription = "Mes anterior"
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureSurface,
                        border = BorderStroke(1.dp, BorderOutline),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = monthPretty,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureSurface,
                        border = BorderStroke(1.dp, BorderOutline),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onShiftMonth(1) }
                            .testTag("payments_next_month")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = "Mes siguiente"
                            )
                        }
                    }

                    Button(
                        onClick = { onSwitchTab(MainTab.EXPORT) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("payments_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Exportar",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Exportar", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Financial Overview Card
        item {
            StudioCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricOverviewRow(
                            label = "RECAUDADO",
                            value = StudioDomain.formatARS(collected),
                            valueColor = EmeraldPrimary,
                            subtitle = "$paidCount de $activeCount alumnos al día",
                            subtitleColor = SuccessGreen
                        )
                        HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                        MetricOverviewRow(
                            label = "POR COBRAR",
                            value = StudioDomain.formatARS(pendingTotal),
                            valueColor = ErrorRed,
                            subtitle = "$overdueCount vencidos · $warnCount por vencer (≤${state.settings.warningHours}h)",
                            subtitleColor = TextSecondary
                        )
                        HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                        MetricOverviewRow(
                            label = "OBJETIVO MENSUAL",
                            value = StudioDomain.formatARS(totalExpected),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            subtitle = "$pct% completado",
                            subtitleColor = TextSecondary
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Avance de cobranza",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (pct / 100f).coerceIn(0f, 1f) },
                            color = EmeraldPrimary,
                            trackColor = SurfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }

        // Search & Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.filters.paymentSearch,
                    onValueChange = onSetPaymentSearch,
                    placeholder = { Text("Buscar alumno en informe...") },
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
                        .testTag("payments_search_input")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        "all" to "Todos (${allRows.size})",
                        "green" to "🟢 Pagados ($paidCount)",
                        "yellow" to "🟡 Por vencer ($warnCount)",
                        "red" to "🔴 Vencidos ($overdueCount)"
                    ).forEach { (key, lbl) ->
                        val selected = state.filters.paymentTraffic == key
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) EmeraldPrimary else PureSurface,
                            border = BorderStroke(1.dp, if (selected) EmeraldPrimary else BorderOutline),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSetPaymentTraffic(key) }
                                .testTag("payments_filter_$key")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Payment Cards
        if (filteredRows.isEmpty()) {
            item {
                EmptyStateBox("No hay alumnos que coincidan con el filtro de pagos.")
            }
        } else if (isWide) {
            val chunks = filteredRows.chunked(2)
            items(chunks) { pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    pair.forEach { row ->
                        Box(modifier = Modifier.weight(1f)) {
                            PaymentStudentCard(
                                row = row,
                                state = state,
                                ym = ym,
                                onSendWhatsApp = { onSendWhatsAppStudent(row.student.id) },
                                onTogglePayment = { onTogglePaymentQuick(row.student.id, ym) }
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(filteredRows, key = { it.student.id }) { row ->
                PaymentStudentCard(
                    row = row,
                    state = state,
                    ym = ym,
                    onSendWhatsApp = { onSendWhatsAppStudent(row.student.id) },
                    onTogglePayment = { onTogglePaymentQuick(row.student.id, ym) }
                )
            }
        }
    }
}

@Composable
private fun MetricOverviewRow(
    label: String,
    value: String,
    valueColor: Color,
    subtitle: String,
    subtitleColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextSecondary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = subtitleColor
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor
        )
    }
}

@Composable
private fun PaymentStudentCard(
    row: PaymentRowModel,
    state: StudioUiState,
    ym: String,
    onSendWhatsApp: () -> Unit,
    onTogglePayment: () -> Unit
) {
    val st = row.student
    val tl = row.trafficLight
    val isGreen = tl.code == TrafficLightCode.GREEN

    StudioCard(modifier = Modifier.testTag("payment_card_${st.id}")) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = st.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = StudioDomain.getStudentPlanLabel(st, state.activities),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = StudioDomain.formatARS(row.fee),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    TrafficLightBadge(info = tl)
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
                        .clickable(onClick = onSendWhatsApp)
                        .testTag("payment_whatsapp_${st.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Chat,
                            contentDescription = "WhatsApp",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "WhatsApp",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = EmeraldPrimary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isGreen) SurfaceContainer else EmeraldPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onTogglePayment)
                        .testTag("payment_toggle_${st.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (isGreen) Icons.AutoMirrored.Filled.Undo else Icons.Filled.Check,
                            contentDescription = if (isGreen) "Anular pago" else "Registrar pago",
                            tint = if (isGreen) MaterialTheme.colorScheme.onSurface else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGreen) "Anular pago" else "Registrar pago",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isGreen) MaterialTheme.colorScheme.onSurface else Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
