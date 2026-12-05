package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.DAYS_ES
import com.example.domain.StudioDomain
import com.example.ui.components.StudioCard
import com.example.ui.state.ActiveModal
import com.example.ui.state.StudioUiState
import com.example.ui.theme.BorderOutline
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryTint
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.TealSecondaryTint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfigScreen(
    state: StudioUiState,
    onUnlockPin: (String) -> Unit,
    onLockConfig: () -> Unit,
    onOpenModal: (ActiveModal) -> Unit,
    onDeletePreset: (String) -> Unit,
    onToggleTemplateActive: (String, Boolean) -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackupClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.filters.configUnlocked && state.settings.pinCode.isNotBlank()) {
        var pinInput by remember { mutableStateOf("") }
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            StudioCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Configuración bloqueada",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Configuración protegida",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Ingresá el PIN configurado para editar salas, precios y horarios.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text("PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_pin_input")
                    )
                    Button(
                        onClick = { onUnlockPin(pinInput) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("config_pin_unlock_button")
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Desbloquear")
                    }
                }
            }
        }
        return
    }

    val sortedTemplates = remember(state.templates) {
        state.templates.sortedWith(
            compareBy<com.example.data.local.ScheduleTemplateEntity> {
                val idx = DAYS_ES.indexOf(it.day)
                if (idx >= 0) idx else 99
            }.thenBy { StudioDomain.minutesOf(it.time) }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Header & Backup Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text(
                        text = "Configuración del Sistema",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Salas (cupos y precios 1x/2x/3x), máximo semanal por actividad, combos personalizados y grilla.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    OutlinedButton(
                        onClick = onExportJsonBackup,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderOutline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PureSurface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("config_export_json")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Respaldo JSON")
                    }

                    OutlinedButton(
                        onClick = onImportJsonBackupClick,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderOutline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PureSurface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("config_import_json")
                    ) {
                        Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restaurar JSON")
                    }

                    OutlinedButton(
                        onClick = { onOpenModal(ActiveModal.StudioSettings) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderOutline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PureSurface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("config_studio_settings")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Estudio y PIN")
                    }

                    if (state.settings.pinCode.isNotBlank()) {
                        OutlinedButton(
                            onClick = onLockConfig,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderOutline),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = "Bloquear", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // 1. SALAS, CUPOS Y PRECIOS DE PLANES
        item {
            StudioCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    SectionHeaderRow(
                        title = "1. Salas, Cupos y Precios (1x / 2x / 3x)",
                        subtitle = "Configurá los cupos de cada sala y los precios según la cantidad de veces por semana.",
                        buttonLabel = "+ Nueva sala",
                        onButtonClick = { onOpenModal(ActiveModal.Room(null)) },
                        testTag = "config_add_room"
                    )

                    state.rooms.forEach { room ->
                        val act = state.getActivity(room.defaultActivityId)
                        val maxFreq = act?.maxWeekly ?: 3
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PureSurface,
                            border = BorderStroke(1.dp, BorderOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = room.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${room.capacity} cupos máximos · Actividad base: ${act?.name ?: "Pilates"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SurfaceContainer,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onOpenModal(ActiveModal.Room(room.id)) }
                                            .testTag("edit_room_${room.id}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = "Editar",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    for (f in 1..maxFreq) {
                                        val price = room.priceFor(f) ?: 0
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = SurfaceContainer
                                        ) {
                                            Text(
                                                text = "${f}x/sem: ${StudioDomain.formatARS(price)}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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

        // 2. ACTIVIDADES Y MÁXIMO SEMANAL
        item {
            StudioCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    SectionHeaderRow(
                        title = "2. Actividades y Frecuencia Máxima",
                        subtitle = "Cada actividad define cuántas veces por semana se puede elegir como máximo.",
                        buttonLabel = "+ Nueva",
                        onButtonClick = { onOpenModal(ActiveModal.Activity(null)) },
                        testTag = "config_add_activity"
                    )

                    state.activities.forEach { act ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PureSurface,
                            border = BorderStroke(1.dp, BorderOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = act.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Máximo: ${act.maxWeekly}x por semana",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = EmeraldPrimary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SurfaceContainer,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenModal(ActiveModal.Activity(act.id)) }
                                        .testTag("edit_activity_${act.id}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "Editar",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. COMBOS Y PLANES PERSONALIZADOS
        item {
            StudioCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    SectionHeaderRow(
                        title = "3. Combos y Planes Personalizados",
                        subtitle = "Plantillas rápidas de combos o precios especiales aplicables en la ficha de cada alumno.",
                        buttonLabel = "+ Nuevo combo",
                        onButtonClick = { onOpenModal(ActiveModal.Preset) },
                        testTag = "config_add_preset"
                    )

                    state.presets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PureSurface,
                            border = BorderStroke(1.dp, BorderOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = StudioDomain.formatARS(preset.price),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = EmeraldPrimary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onDeletePreset(preset.id) }
                                        .testTag("delete_preset_${preset.id}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "Quitar",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = ErrorRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. GRILLA SEMANAL
        item {
            StudioCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    SectionHeaderRow(
                        title = "4. Grilla Semanal (Mañana y Tarde)",
                        subtitle = "${sortedTemplates.size} horarios semanales configurados.",
                        buttonLabel = "+ Horario",
                        onButtonClick = { onOpenModal(ActiveModal.Schedule(isOneOff = false)) },
                        testTag = "config_add_schedule"
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderOutline),
                        color = PureSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            sortedTemplates.forEachIndexed { idx, tpl ->
                                if (idx > 0) HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                                val count = state.enrollmentCountForTemplate(tpl.id)
                                val room = state.getRoom(tpl.roomId)
                                val cap = room?.capacity ?: 7
                                val isTarde = StudioDomain.isAfternoon(tpl.time)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = tpl.day,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            Text(
                                                text = tpl.time,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isTarde) TealSecondaryTint else EmeraldPrimaryTint
                                            ) {
                                                Text(
                                                    text = if (isTarde) "Tarde" else "Mañana",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isTarde) TealSecondary else EmeraldPrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${room?.name ?: "Sala"} · $count/$cap inscritos",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = TextSecondary
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SurfaceContainer,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onToggleTemplateActive(tpl.id, tpl.active) }
                                            .testTag("toggle_template_${tpl.id}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = if (tpl.active) "Activo" else "Pausado",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (tpl.active) EmeraldPrimary else TextMuted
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
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onButtonClick: () -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
        Spacer(Modifier.width(8.dp))
        Button(
            onClick = onButtonClick,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 44.dp)
                .testTag(testTag)
        ) {
            Text(
                text = buttonLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}
