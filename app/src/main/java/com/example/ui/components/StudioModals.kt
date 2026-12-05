package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.DAYS_ES
import com.example.domain.StudioDomain
import com.example.ui.state.ActiveModal
import com.example.ui.state.StudioUiState
import com.example.ui.state.StudioViewModel
import com.example.ui.theme.BorderOutline
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryTint
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceDim
import com.example.ui.theme.TextSecondary

@Composable
fun StudioModalHost(
    modal: ActiveModal,
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    when (modal) {
        is ActiveModal.Student -> StudentModalDialog(
            studentId = modal.studentId,
            state = state,
            onDismiss = viewModel::closeModal,
            onSave = viewModel::saveStudent,
            onToggleEnrollment = viewModel::toggleStudentEnrollment
        )
        is ActiveModal.Room -> RoomModalDialog(
            roomId = modal.roomId,
            state = state,
            onDismiss = viewModel::closeModal,
            onSave = viewModel::saveRoom
        )
        is ActiveModal.Activity -> ActivityModalDialog(
            activityId = modal.activityId,
            state = state,
            onDismiss = viewModel::closeModal,
            onSave = viewModel::saveActivity
        )
        is ActiveModal.Preset -> PresetModalDialog(
            onDismiss = viewModel::closeModal,
            onSave = viewModel::savePreset
        )
        is ActiveModal.AddBooking -> AddBookingModalDialog(
            sessionKey = modal.sessionKey,
            state = state,
            onDismiss = viewModel::closeModal,
            onSave = viewModel::saveBooking
        )
        is ActiveModal.Schedule -> ScheduleModalDialog(
            isOneOff = modal.isOneOff,
            state = state,
            onDismiss = viewModel::closeModal,
            onSave = viewModel::saveSchedule
        )
        is ActiveModal.Payment -> PaymentModalDialog(
            studentId = modal.studentId,
            state = state,
            onDismiss = viewModel::closeModal,
            onSave = viewModel::savePayment
        )
        is ActiveModal.StudioSettings -> StudioSettingsModalDialog(
            state = state,
            onDismiss = viewModel::closeModal,
            onSave = viewModel::saveStudioSettings
        )
    }
}

@Composable
private fun ModalContainer(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = PureSurface,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar")
                    }
                }
                HorizontalDivider(
                    color = BorderOutline,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun ModalFooterButtons(
    confirmText: String,
    confirmEnabled: Boolean = true,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmTag: String = "modal_confirm_button"
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SurfaceContainer,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onCancel)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Cancelar",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Button(
            onClick = onConfirm,
            enabled = confirmEnabled,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Color.White
            ),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag(confirmTag)
        ) {
            Text(text = confirmText, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun <T> ModalDropdownField(
    label: String,
    selectedLabel: String,
    items: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextSecondary,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Box {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PureSurface,
                border = BorderStroke(1.dp, BorderOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = selectedLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = label, tint = TextSecondary)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                items.forEach { (value, text) ->
                    DropdownMenuItem(
                        text = { Text(text) },
                        onClick = {
                            onSelect(value)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentModalDialog(
    studentId: String?,
    state: StudioUiState,
    onDismiss: () -> Unit,
    onSave: (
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
        notes: String
    ) -> Unit,
    onToggleEnrollment: (String, String, Boolean) -> Unit
) {
    val existing = studentId?.let { id -> state.students.firstOrNull { it.id == id } }

    var name by remember(studentId) { mutableStateOf(existing?.name ?: "") }
    var phone by remember(studentId) { mutableStateOf(existing?.phone ?: "") }
    var activityId by remember(studentId) {
        mutableStateOf(existing?.activityId ?: state.activities.firstOrNull()?.id.orEmpty())
    }
    var roomId by remember(studentId) {
        mutableStateOf(existing?.roomId ?: state.rooms.firstOrNull()?.id.orEmpty())
    }
    var weeklyPlan by remember(studentId) { mutableIntStateOf(existing?.weeklyPlan ?: 2) }
    var isCustomPlan by remember(studentId) { mutableStateOf(existing?.isCustomPlan ?: false) }
    var customDesc by remember(studentId) { mutableStateOf(existing?.customDescription ?: "") }
    var customPriceText by remember(studentId) { mutableStateOf(existing?.customPrice?.toString() ?: "") }
    var active by remember(studentId) { mutableStateOf(existing?.active ?: true) }

    val selectedActivity = state.getActivity(activityId)
    val selectedRoom = state.getRoom(roomId)
    val maxFreq = (selectedActivity?.maxWeekly ?: 3).coerceAtLeast(1)
    if (weeklyPlan > maxFreq) weeklyPlan = maxFreq

    val freqOptions = (1..maxFreq).map { f ->
        val p = selectedRoom?.priceFor(f) ?: ((selectedRoom?.price1x ?: 24000) * f)
        f to "$f x semana (${StudioDomain.formatARS(p)})"
    }

    ModalContainer(
        title = if (existing != null) "Editar Ficha de Alumno" else "Nuevo Alumno",
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nombre y Apellido") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("modal_student_name")
        )

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("WhatsApp (con código país)") },
            placeholder = { Text("54911...") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("modal_student_phone")
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ModalDropdownField(
                label = "Actividad (máx/sem)",
                selectedLabel = "${selectedActivity?.name ?: "Actividad"} (${maxFreq}x)",
                items = state.activities.map { it.id to "${it.name} (máx ${it.maxWeekly}x/sem)" },
                onSelect = { activityId = it },
                modifier = Modifier.weight(1f)
            )
            ModalDropdownField(
                label = "Sala",
                selectedLabel = selectedRoom?.name ?: "Sala",
                items = state.rooms.map { it.id to it.name },
                onSelect = { roomId = it },
                modifier = Modifier.weight(1f)
            )
        }

        ModalDropdownField(
            label = "Plan estándar por frecuencia",
            selectedLabel = freqOptions.firstOrNull { it.first == weeklyPlan }?.second
                ?: "$weeklyPlan x semana",
            items = freqOptions,
            onSelect = { weeklyPlan = it }
        )

        // Custom Plan Box
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceDim,
            border = BorderStroke(1.dp, BorderOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isCustomPlan = !isCustomPlan }
                ) {
                    Checkbox(
                        checked = isCustomPlan,
                        onCheckedChange = { isCustomPlan = it },
                        colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Personalizar descripción y precio (Combo / Especial)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                if (isCustomPlan) {
                    if (state.presets.isNotEmpty()) {
                        ModalDropdownField(
                            label = "Aplicar preset de Configuración (opcional)",
                            selectedLabel = "-- Elegir combo predefinido --",
                            items = state.presets.map { it to "${it.title} (${StudioDomain.formatARS(it.price)})" },
                            onSelect = { preset ->
                                customDesc = preset.title
                                customPriceText = preset.price.toString()
                            }
                        )
                    }
                    OutlinedTextField(
                        value = customDesc,
                        onValueChange = { customDesc = it },
                        label = { Text("Descripción del combo") },
                        placeholder = { Text("Ej: Combo Pilates + Stretching") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customPriceText,
                        onValueChange = { customPriceText = it.filter(Char::isDigit) },
                        label = { Text("Precio mensual ($)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (existing != null && state.templates.isNotEmpty()) {
            val enrolledSet = remember(state.snapshot.enrollments, existing.id) {
                state.snapshot.enrollments.filter { it.studentId == existing.id }.map { it.templateId }.toSet()
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Turnos fijos semanales",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.templates
                        .filter { it.active }
                        .sortedWith(compareBy<com.example.data.local.ScheduleTemplateEntity> {
                            DAYS_ES.indexOf(it.day)
                        }.thenBy { StudioDomain.minutesOf(it.time) })
                        .forEach { tpl ->
                            val isSelected = tpl.id in enrolledSet
                            FilterChip(
                                selected = isSelected,
                                onClick = { onToggleEnrollment(tpl.id, existing.id, !isSelected) },
                                label = {
                                    Text(
                                        text = "${tpl.day.take(3)} ${tpl.time}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimaryTint,
                                    selectedLabelColor = EmeraldPrimary
                                )
                            )
                        }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { active = !active }
        ) {
            Checkbox(
                checked = active,
                onCheckedChange = { active = it },
                colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary)
            )
            Spacer(Modifier.width(4.dp))
            Text("Alumno activo", style = MaterialTheme.typography.bodyMedium)
        }

        ModalFooterButtons(
            confirmText = "Guardar ficha",
            confirmEnabled = name.trim().isNotEmpty(),
            onCancel = onDismiss,
            onConfirm = {
                onSave(
                    existing?.id,
                    name,
                    phone,
                    activityId,
                    roomId,
                    weeklyPlan,
                    isCustomPlan,
                    customDesc,
                    customPriceText.toIntOrNull(),
                    active,
                    existing?.notes ?: ""
                )
            },
            confirmTag = "modal_student_save"
        )
    }
}

@Composable
private fun RoomModalDialog(
    roomId: String?,
    state: StudioUiState,
    onDismiss: () -> Unit,
    onSave: (String?, String, Int, String, Int, Int, Int, Int) -> Unit
) {
    val existing = roomId?.let { id -> state.rooms.firstOrNull { it.id == id } }
    var name by remember(roomId) { mutableStateOf(existing?.name ?: "") }
    var capacityText by remember(roomId) { mutableStateOf((existing?.capacity ?: 7).toString()) }
    var defaultAct by remember(roomId) {
        mutableStateOf(existing?.defaultActivityId ?: state.activities.firstOrNull()?.id.orEmpty())
    }
    var p1 by remember(roomId) { mutableStateOf((existing?.price1x ?: 24000).toString()) }
    var p2 by remember(roomId) { mutableStateOf((existing?.price2x ?: 36000).toString()) }
    var p3 by remember(roomId) { mutableStateOf((existing?.price3x ?: 46000).toString()) }
    var p4 by remember(roomId) { mutableStateOf((existing?.price4x ?: 0).toString()) }

    ModalContainer(
        title = if (existing != null) "Editar Sala y Precios" else "Nueva Sala",
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nombre de la sala") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = capacityText,
                onValueChange = { capacityText = it.filter(Char::isDigit) },
                label = { Text("Cupos máximos") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            ModalDropdownField(
                label = "Actividad base",
                selectedLabel = state.getActivity(defaultAct)?.name ?: "Actividad",
                items = state.activities.map { it.id to it.name },
                onSelect = { defaultAct = it },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = p1,
                onValueChange = { p1 = it.filter(Char::isDigit) },
                label = { Text("1x/sem ($)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = p2,
                onValueChange = { p2 = it.filter(Char::isDigit) },
                label = { Text("2x/sem ($)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = p3,
                onValueChange = { p3 = it.filter(Char::isDigit) },
                label = { Text("3x/sem ($)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = p4,
                onValueChange = { p4 = it.filter(Char::isDigit) },
                label = { Text("4x/sem ($ opc.)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        ModalFooterButtons(
            confirmText = "Guardar",
            confirmEnabled = name.trim().isNotEmpty(),
            onCancel = onDismiss,
            onConfirm = {
                onSave(
                    existing?.id,
                    name,
                    capacityText.toIntOrNull() ?: 7,
                    defaultAct,
                    p1.toIntOrNull() ?: 24000,
                    p2.toIntOrNull() ?: 36000,
                    p3.toIntOrNull() ?: 46000,
                    p4.toIntOrNull() ?: 0
                )
            }
        )
    }
}

@Composable
private fun ActivityModalDialog(
    activityId: String?,
    state: StudioUiState,
    onDismiss: () -> Unit,
    onSave: (String?, String, Int) -> Unit
) {
    val existing = activityId?.let { id -> state.activities.firstOrNull { it.id == id } }
    var name by remember(activityId) { mutableStateOf(existing?.name ?: "") }
    var maxWeeklyText by remember(activityId) { mutableStateOf((existing?.maxWeekly ?: 3).toString()) }

    ModalContainer(
        title = if (existing != null) "Editar Actividad" else "Nueva Actividad",
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nombre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = maxWeeklyText,
            onValueChange = { maxWeeklyText = it.filter(Char::isDigit) },
            label = { Text("Máximo de veces por semana permitidas (1–6)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        ModalFooterButtons(
            confirmText = "Guardar",
            confirmEnabled = name.trim().isNotEmpty(),
            onCancel = onDismiss,
            onConfirm = {
                onSave(existing?.id, name, maxWeeklyText.toIntOrNull() ?: 3)
            }
        )
    }
}

@Composable
private fun PresetModalDialog(
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }

    ModalContainer(
        title = "Nuevo Combo / Plan Personalizado",
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Descripción del combo o plan") },
            placeholder = { Text("Ej: Combo Pilates 2x + Funcional 1x") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = priceText,
            onValueChange = { priceText = it.filter(Char::isDigit) },
            label = { Text("Precio mensual ($)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        ModalFooterButtons(
            confirmText = "Guardar combo",
            confirmEnabled = title.trim().isNotEmpty() && (priceText.toIntOrNull() ?: 0) > 0,
            onCancel = onDismiss,
            onConfirm = { onSave(title, priceText.toIntOrNull() ?: 0) }
        )
    }
}

@Composable
private fun AddBookingModalDialog(
    sessionKey: String,
    state: StudioUiState,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val activeStudents = remember(state.students) {
        state.students.filter { it.active }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }
    var selectedId by remember(sessionKey) { mutableStateOf(activeStudents.firstOrNull()?.id.orEmpty()) }
    val selectedName = activeStudents.firstOrNull { it.id == selectedId }?.name ?: "Seleccionar alumno"

    ModalContainer(
        title = "Sumar alumno al turno",
        onDismiss = onDismiss
    ) {
        if (activeStudents.isEmpty()) {
            Text("No hay alumnos activos disponibles.", color = TextSecondary)
        } else {
            ModalDropdownField(
                label = "Seleccionar alumno",
                selectedLabel = selectedName,
                items = activeStudents.map { it.id to it.name },
                onSelect = { selectedId = it }
            )
        }
        ModalFooterButtons(
            confirmText = "Agregar",
            confirmEnabled = selectedId.isNotBlank(),
            onCancel = onDismiss,
            onConfirm = { onSave(sessionKey, selectedId) }
        )
    }
}

@Composable
private fun ScheduleModalDialog(
    isOneOff: Boolean,
    state: StudioUiState,
    onDismiss: () -> Unit,
    onSave: (Boolean, String, String, String, String, String) -> Unit
) {
    var dateIso by remember(isOneOff) { mutableStateOf(state.filters.viewDate) }
    var day by remember(isOneOff) { mutableStateOf(DAYS_ES.first()) }
    var time by remember(isOneOff) { mutableStateOf("18:00") }
    var roomId by remember(isOneOff) { mutableStateOf(state.rooms.firstOrNull()?.id.orEmpty()) }
    var activityId by remember(isOneOff) { mutableStateOf(state.activities.firstOrNull()?.id.orEmpty()) }

    ModalContainer(
        title = if (isOneOff) "Nueva Clase Extraordinaria" else "Nuevo Horario Semanal",
        onDismiss = onDismiss
    ) {
        if (isOneOff) {
            OutlinedTextField(
                value = dateIso,
                onValueChange = { dateIso = it },
                label = { Text("Fecha (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            ModalDropdownField(
                label = "Día de la semana",
                selectedLabel = day,
                items = DAYS_ES.map { it to it },
                onSelect = { day = it }
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = time,
                onValueChange = { time = it },
                label = { Text("Hora (ej: 17:00)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            ModalDropdownField(
                label = "Sala",
                selectedLabel = state.getRoom(roomId)?.name ?: "Sala",
                items = state.rooms.map { it.id to it.name },
                onSelect = { roomId = it },
                modifier = Modifier.weight(1f)
            )
        }
        ModalDropdownField(
            label = "Actividad",
            selectedLabel = state.getActivity(activityId)?.name ?: "Actividad",
            items = state.activities.map { it.id to it.name },
            onSelect = { activityId = it }
        )

        ModalFooterButtons(
            confirmText = "Crear horario",
            confirmEnabled = time.isNotBlank() && roomId.isNotBlank(),
            onCancel = onDismiss,
            onConfirm = { onSave(isOneOff, dateIso, day, time, roomId, activityId) }
        )
    }
}

@Composable
private fun PaymentModalDialog(
    studentId: String,
    state: StudioUiState,
    onDismiss: () -> Unit,
    onSave: (String, Int, String, Boolean) -> Unit
) {
    val st = state.students.firstOrNull { it.id == studentId } ?: return
    val ym = state.filters.selectedMonth
    val fee = StudioDomain.getStudentFee(st, state.rooms, state.activities)
    val prevPaid = state.getPaymentMap()[ym to studentId]?.paidAmount ?: 0
    val suggested = if (prevPaid in 1 until fee) fee - prevPaid else fee

    var amountText by remember(studentId, ym) { mutableStateOf(suggested.toString()) }
    var method by remember(studentId, ym) { mutableStateOf("Transferencia MP") }
    var isPartial by remember(studentId, ym) { mutableStateOf(false) }

    ModalContainer(
        title = "Registrar Cobro · ${st.name}",
        subtitle = "${StudioDomain.prettyMonth(ym)} · Cuota total: ${StudioDomain.formatARS(fee)}",
        onDismiss = onDismiss
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter(Char::isDigit) },
                label = { Text("Monto recibido ($)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("modal_payment_amount")
            )
            ModalDropdownField(
                label = "Medio de pago",
                selectedLabel = method,
                items = listOf(
                    "Transferencia MP" to "Transferencia MP",
                    "Efectivo" to "Efectivo",
                    "Débito / Tarjeta" to "Débito / Tarjeta"
                ),
                onSelect = { method = it },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { isPartial = !isPartial }
        ) {
            Checkbox(
                checked = isPartial,
                onCheckedChange = { isPartial = it },
                colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Es seña / pago parcial (mantiene saldo pendiente)",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        ModalFooterButtons(
            confirmText = "Confirmar cobro",
            confirmEnabled = (amountText.toIntOrNull() ?: 0) > 0,
            onCancel = onDismiss,
            onConfirm = {
                onSave(studentId, amountText.toIntOrNull() ?: 0, method, isPartial)
            },
            confirmTag = "modal_payment_confirm"
        )
    }
}

@Composable
private fun StudioSettingsModalDialog(
    state: StudioUiState,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, String) -> Unit
) {
    var studio by remember { mutableStateOf(state.settings.studio) }
    var lauraPhone by remember { mutableStateOf(state.settings.lauraPhone) }
    var dueDayText by remember { mutableStateOf(state.settings.dueDay.toString()) }
    var warnHoursText by remember { mutableStateOf(state.settings.warningHours.toString()) }
    var pinCode by remember { mutableStateOf(state.settings.pinCode) }

    ModalContainer(
        title = "Ajustes del Estudio y Vencimientos",
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = studio,
            onValueChange = { studio = it },
            label = { Text("Nombre del estudio") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = lauraPhone,
            onValueChange = { lauraPhone = it },
            label = { Text("WhatsApp de coordinación (Laura)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = dueDayText,
                onValueChange = { dueDayText = it.filter(Char::isDigit) },
                label = { Text("Día vencimiento (1–28)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = warnHoursText,
                onValueChange = { warnHoursText = it.filter(Char::isDigit) },
                label = { Text("Alerta previa (hs)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = pinCode,
            onValueChange = { pinCode = it },
            label = { Text("PIN de Configuración (opcional)") },
            placeholder = { Text("Vacío = sin bloqueo") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        ModalFooterButtons(
            confirmText = "Guardar ajustes",
            onCancel = onDismiss,
            onConfirm = {
                onSave(
                    studio,
                    lauraPhone,
                    dueDayText.toIntOrNull() ?: 10,
                    warnHoursText.toIntOrNull() ?: 40,
                    pinCode
                )
            }
        )
    }
}
