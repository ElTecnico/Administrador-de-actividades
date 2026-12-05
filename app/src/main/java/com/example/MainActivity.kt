package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.StudioBottomBar
import com.example.ui.components.StudioModalHost
import com.example.ui.components.StudioNavRail
import com.example.ui.components.StudioTopHeader
import com.example.ui.screens.AgendaScreen
import com.example.ui.screens.ConfigScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.state.ActiveModal
import com.example.ui.state.MainTab
import com.example.ui.state.StudioUiEvent
import com.example.ui.state.StudioViewModel
import com.example.ui.theme.BorderOutline
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NeutralBackground
import com.example.util.ExportHelper

class MainActivity : ComponentActivity() {
    private val viewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                StudioAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun StudioAppRoot(viewModel: StudioViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                viewModel.importBackupJson(content)
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is StudioUiEvent.ShowToast -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is StudioUiEvent.CopyToClipboard -> {
                    ExportHelper.copyToClipboard(context, event.text)
                    snackbarHostState.showSnackbar(event.toastMessage)
                }
                is StudioUiEvent.OpenWhatsApp -> {
                    val launched = ExportHelper.openWhatsApp(context, event.phone, event.message)
                    val msg = if (launched) event.toastMessage else "No se pudo abrir WhatsApp en este dispositivo"
                    snackbarHostState.showSnackbar(msg)
                }
                is StudioUiEvent.ExportPdf -> {
                    val ok = ExportHelper.generateAndSharePdf(
                        context = context,
                        monthKey = event.monthKey,
                        studioName = event.studioName,
                        rows = event.rows,
                        collected = event.collected,
                        pending = event.pending,
                        paidCount = event.paidCount,
                        totalCount = event.totalCount
                    )
                    snackbarHostState.showSnackbar(
                        if (ok) "PDF generado (${event.monthKey})" else "No se pudo generar el PDF"
                    )
                }
                is StudioUiEvent.ExportCsv -> {
                    val ok = ExportHelper.shareTextFile(
                        context = context,
                        fileName = event.fileName,
                        mimeType = "text/csv",
                        content = event.csvContent,
                        chooserTitle = "Exportar planilla CSV"
                    )
                    snackbarHostState.showSnackbar(
                        if (ok) "Planilla CSV lista" else "Error al exportar CSV"
                    )
                }
                is StudioUiEvent.ExportJson -> {
                    val ok = ExportHelper.shareTextFile(
                        context = context,
                        fileName = event.fileName,
                        mimeType = "application/json",
                        content = event.jsonContent,
                        chooserTitle = "Exportar respaldo JSON"
                    )
                    snackbarHostState.showSnackbar(
                        if (ok) "Respaldo JSON exportado" else "Error al exportar respaldo"
                    )
                }
            }
        }
    }

    // Handle back button when modal is open or when on a secondary tab
    val activeModal = state.filters.activeModal
    BackHandler(enabled = activeModal != null || state.filters.activeTab != MainTab.AGENDA) {
        if (activeModal != null) {
            viewModel.closeModal()
        } else {
            viewModel.switchTab(MainTab.AGENDA)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralBackground)
    ) {
        val isCompact = maxWidth < 600.dp
        val isWide = maxWidth >= 840.dp

        Scaffold(
            containerColor = NeutralBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                StudioTopHeader(
                    studioName = state.settings.studio,
                    isCompact = isCompact,
                    onNewStudentClick = { viewModel.openModal(ActiveModal.Student(null)) }
                )
            },
            bottomBar = {
                if (!isWide) {
                    Column {
                        HorizontalDivider(color = BorderOutline, thickness = 1.dp)
                        StudioBottomBar(
                            activeTab = state.filters.activeTab,
                            configUnlocked = state.filters.configUnlocked,
                            onSelectTab = viewModel::switchTab
                        )
                    }
                }
            }
        ) { innerPadding ->
            if (!state.isReady) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWide) {
                        StudioNavRail(
                            activeTab = state.filters.activeTab,
                            configUnlocked = state.filters.configUnlocked,
                            onSelectTab = viewModel::switchTab
                        )
                        VerticalDivider(
                            color = BorderOutline,
                            thickness = 1.dp,
                            modifier = Modifier.fillMaxHeight()
                        )
                    }

                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1100.dp)
                                .fillMaxHeight()
                        ) {
                            when (state.filters.activeTab) {
                                MainTab.AGENDA -> AgendaScreen(
                                    state = state,
                                    isWide = isWide,
                                    onSetViewDate = viewModel::setViewDate,
                                    onSetRoomFilter = viewModel::setRoomFilter,
                                    onSetShiftFilter = viewModel::setShiftFilter,
                                    onOpenModal = viewModel::openModal,
                                    onSwitchTab = viewModel::switchTab,
                                    onCopyDailyText = viewModel::copyDailyText,
                                    onSendWhatsAppLaura = viewModel::sendWhatsAppLaura,
                                    onBulkMarkPresent = viewModel::bulkMarkPresent,
                                    onSetAttendance = viewModel::setAttendanceStatus,
                                    onTogglePaymentQuick = viewModel::togglePaymentQuick
                                )
                                MainTab.STUDENTS -> StudentsScreen(
                                    state = state,
                                    isWide = isWide,
                                    onSetSimulatedDay = viewModel::setSimulatedDay,
                                    onSetSearch = viewModel::setStudentSearch,
                                    onSetTrafficFilter = viewModel::setStudentTraffic,
                                    onSetPlanFilter = viewModel::setStudentPlan,
                                    onSetStatusFilter = viewModel::setStudentStatus,
                                    onOpenModal = viewModel::openModal,
                                    onTogglePaymentQuick = viewModel::togglePaymentQuick,
                                    onSendWhatsAppStudent = viewModel::sendWhatsAppStudent
                                )
                                MainTab.PAYMENTS -> PaymentsScreen(
                                    state = state,
                                    isWide = isWide,
                                    onShiftMonth = viewModel::shiftMonth,
                                    onSwitchTab = viewModel::switchTab,
                                    onSetPaymentSearch = viewModel::setPaymentSearch,
                                    onSetPaymentTraffic = viewModel::setPaymentTraffic,
                                    onTogglePaymentQuick = viewModel::togglePaymentQuick,
                                    onSendWhatsAppStudent = viewModel::sendWhatsAppStudent
                                )
                                MainTab.EXPORT -> ExportScreen(
                                    state = state,
                                    onShiftMonth = viewModel::shiftMonth,
                                    onSelectFormat = viewModel::setExportFormat,
                                    onRunExport = viewModel::runExport
                                )
                                MainTab.CONFIG -> ConfigScreen(
                                    state = state,
                                    onUnlockPin = viewModel::unlockConfig,
                                    onLockConfig = viewModel::lockConfig,
                                    onOpenModal = viewModel::openModal,
                                    onDeletePreset = viewModel::deletePreset,
                                    onToggleTemplateActive = viewModel::toggleTemplateActive,
                                    onExportJsonBackup = viewModel::exportBackupJson,
                                    onImportJsonBackupClick = {
                                        importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (activeModal != null) {
                StudioModalHost(
                    modal = activeModal,
                    state = state,
                    viewModel = viewModel
                )
            }
        }
    }
}
