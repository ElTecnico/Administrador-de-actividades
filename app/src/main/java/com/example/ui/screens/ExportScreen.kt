package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.domain.StudioDomain
import com.example.domain.TrafficLightCode
import com.example.ui.components.StudioCard
import com.example.ui.components.TrafficLightBadge
import com.example.ui.state.ExportFormat
import com.example.ui.state.StudioUiState
import com.example.ui.theme.BorderOutline
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryTint
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.TextSecondary

@Composable
fun ExportScreen(
    state: StudioUiState,
    onShiftMonth: (Int) -> Unit,
    onSelectFormat: (ExportFormat) -> Unit,
    onRunExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ym = state.filters.selectedMonth
    val monthPretty = StudioDomain.prettyMonth(ym)
    val selectedFormat = state.filters.exportFormat

    val previewData = remember(state.snapshot, ym) {
        val active = state.students.filter { it.active }.sortedBy { it.name }
        var collected = 0
        var paidCount = 0
        val sampleRows = active.map { st ->
            val tl = state.getTrafficLight(st, ym)
            if (tl.code == TrafficLightCode.GREEN) {
                collected += tl.amount
                paidCount++
            }
            Triple(st, tl, StudioDomain.getStudentPlanLabel(st, state.activities))
        }
        Triple(collected, paidCount, sampleRows)
    }

    val collected = previewData.first
    val paidCount = previewData.second
    val rows = previewData.third

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Exportar Reporte Mensual · $monthPretty",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Generá el reporte en PDF para imprimir/archivar o descargá la planilla Excel (CSV) con todos los alumnos y planes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureSurface,
                        border = BorderStroke(1.dp, BorderOutline),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onShiftMonth(-1) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "Mes anterior")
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
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Mes siguiente")
                        }
                    }
                }
            }
        }

        // Format Selector Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FormatChoiceCard(
                    title = "Documento PDF (Imprimir / Guardar)",
                    badge = "Editorial",
                    description = "Incluye resumen financiero, estado del semáforo por alumno y detalle de planes personalizados.",
                    icon = Icons.Filled.PictureAsPdf,
                    selected = selectedFormat == ExportFormat.PDF,
                    onClick = { onSelectFormat(ExportFormat.PDF) },
                    testTag = "export_format_pdf"
                )

                FormatChoiceCard(
                    title = "Planilla Excel (.csv)",
                    badge = "Planilla",
                    description = "Archivo CSV compatible con Excel y Google Sheets con cuotas, teléfonos y estado del semáforo.",
                    icon = Icons.Filled.TableChart,
                    selected = selectedFormat == ExportFormat.CSV,
                    onClick = { onSelectFormat(ExportFormat.CSV) },
                    testTag = "export_format_csv"
                )
            }
        }

        // Preview Card
        item {
            StudioCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    Text(
                        text = "Vista previa del reporte ($monthPretty)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "Recaudado",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = StudioDomain.formatARS(collected),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = EmeraldPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Alumnos al día",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "$paidCount / ${rows.size}",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    HorizontalDivider(color = BorderSubtle, thickness = 1.dp)

                    rows.take(5).forEach { (st, tl, planLabel) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = st.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = planLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = StudioDomain.formatARS(tl.amount),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            Spacer(Modifier.width(8.dp))
                            TrafficLightBadge(info = tl)
                        }
                    }

                    if (rows.size > 5) {
                        Text(
                            text = "... y ${rows.size - 5} alumnos más incluidos en el archivo.",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Primary Export CTA
        item {
            Button(
                onClick = onRunExport,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("run_export_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = "Generar reporte",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (selectedFormat == ExportFormat.PDF) {
                        "Generar Documento PDF ($monthPretty)"
                    } else {
                        "Generar Planilla CSV ($monthPretty)"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun FormatChoiceCard(
    title: String,
    badge: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) EmeraldPrimary else BorderOutline
        ),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (selected) EmeraldPrimary else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (selected) EmeraldPrimaryTint else SurfaceContainer
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) EmeraldPrimary else TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
