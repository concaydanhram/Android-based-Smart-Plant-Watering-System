package com.smartplant.watering.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartplant.watering.data.model.Actuator
import com.smartplant.watering.data.model.ConnectionState
import com.smartplant.watering.data.model.DeviceConfig
import com.smartplant.watering.data.model.DeviceStatus
import com.smartplant.watering.data.model.Telemetry
import com.smartplant.watering.ui.dashboard.components.ControlCard
import com.smartplant.watering.ui.dashboard.components.SaveBar
import com.smartplant.watering.ui.dashboard.components.SensorCard
import com.smartplant.watering.ui.dashboard.components.StatusCard
import com.smartplant.watering.ui.theme.HumidityColor
import com.smartplant.watering.ui.theme.LightColor
import com.smartplant.watering.ui.theme.SmartPlantTheme
import com.smartplant.watering.ui.theme.SoilColor
import kotlin.math.roundToInt

/** Lux value that fills the light progress bar. */
private const val LIGHT_FULL_SCALE_LUX = 2000f

@Composable
fun DashboardRoute(
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    DashboardScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onAutoChange = viewModel::setAuto,
        onManualChange = viewModel::setManualOn,
        onThresholdChange = viewModel::setThreshold,
        onRestore = viewModel::restore,
        onSave = viewModel::save,
        onRetry = viewModel::reconnect,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    snackbarHostState: SnackbarHostState,
    onAutoChange: (Actuator, Boolean) -> Unit,
    onManualChange: (Actuator, Boolean) -> Unit,
    onThresholdChange: (ControlSpec, Float) -> Unit,
    onRestore: () -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Smart Greenhouse") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            SaveBar(
                hasChanges = state.hasChanges,
                canSave = state.canSave,
                isSaving = state.isSaving,
                awaitingConfirmation = state.awaitingConfirmation,
                onRestore = onRestore,
                onSave = onSave,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                StatusCard(
                    connection = state.connection,
                    deviceStatus = state.deviceStatus,
                    telemetryStale = state.telemetryStale,
                    lastUpdate = state.telemetry?.receivedAt,
                    lastUpdateFromBroker = state.telemetry?.fromRetained == true,
                    onRetry = onRetry,
                )
            }

            item { SectionTitle("Cảm biến") }
            item { SensorSection(state.telemetry) }

            item { SectionTitle("Cấu hình ESP32") }
            if (state.deviceConfig == null) {
                item {
                    Text(
                        text = "Chưa nhận được cấu hình từ ESP32, đang hiển thị giá trị mặc định.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(ControlSpecs, key = { it.actuator }) { spec ->
                ControlCard(
                    spec = spec,
                    config = state.draft[spec.actuator],
                    deviceConfig = state.deviceConfig?.get(spec.actuator),
                    isRunning = state.telemetry?.isRunning(spec.actuator),
                    onAutoChange = { onAutoChange(spec.actuator, it) },
                    onManualChange = { onManualChange(spec.actuator, it) },
                    onThresholdChange = { onThresholdChange(spec, it) },
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun SensorSection(telemetry: Telemetry?) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SensorCard(
            title = "Độ ẩm đất",
            value = telemetry?.let { "${it.soilMoisture}%" },
            progress = telemetry?.soilMoisture?.div(100f),
            valid = telemetry?.soilValid ?: true,
            accent = SoilColor,
        )
        SensorCard(
            title = "Độ ẩm không khí",
            value = telemetry?.let { "${it.airHumidity.safeRound()}%" },
            progress = telemetry?.airHumidity?.div(100f),
            valid = telemetry?.let { it.dhtValid && !it.airHumidity.isNaN() } ?: true,
            accent = HumidityColor,
        )
        SensorCard(
            title = "Ánh sáng",
            value = telemetry?.let { "${it.lightLux.safeRound()} lux" },
            progress = telemetry?.lightLux?.div(LIGHT_FULL_SCALE_LUX),
            valid = telemetry?.let { it.lightValid && !it.lightLux.isNaN() } ?: true,
            accent = LightColor,
        )
    }
}

private fun Float.safeRound(): Int = if (isNaN()) 0 else roundToInt()

private fun Telemetry.isRunning(actuator: Actuator): Boolean = when (actuator) {
    Actuator.PUMP -> pumpOn
    Actuator.FAN -> fanOn
    Actuator.LIGHT -> lightOn
}

@Preview(showBackground = true)
@Composable
private fun DashboardPreview() {
    val config = DeviceConfig()
    SmartPlantTheme {
        DashboardScreen(
            state = DashboardUiState(
                connection = ConnectionState.Connected,
                deviceStatus = DeviceStatus.ONLINE,
                telemetry = Telemetry(
                    soilMoisture = 42,
                    soilValid = true,
                    airHumidity = 68f,
                    temperature = 29f,
                    dhtValid = true,
                    lightLux = 540f,
                    lightValid = true,
                    pumpOn = true,
                    fanOn = false,
                    lightOn = false,
                    receivedAt = System.currentTimeMillis(),
                ),
                deviceConfig = config,
                draft = config,
            ),
            snackbarHostState = SnackbarHostState(),
            onAutoChange = { _, _ -> },
            onManualChange = { _, _ -> },
            onThresholdChange = { _, _ -> },
            onRestore = {},
            onSave = {},
            onRetry = {},
        )
    }
}
