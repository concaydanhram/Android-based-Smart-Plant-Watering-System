package com.smartplant.watering.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartplant.watering.SmartPlantApplication
import com.smartplant.watering.data.model.Actuator
import com.smartplant.watering.data.model.DeviceConfig
import com.smartplant.watering.data.model.DeviceStatus
import com.smartplant.watering.data.repository.GreenhouseRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val repository: GreenhouseRepository,
) : ViewModel() {

    /** Local editor state; [edits] == null means "show what the device runs". */
    private data class EditorState(
        val edits: DeviceConfig? = null,
        val sent: DeviceConfig? = null,
        val isSaving: Boolean = false,
    )

    private val editor = MutableStateFlow(EditorState())

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    private val clock: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000)
        }
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.connectionState,
        repository.deviceStatus,
        repository.telemetry,
        repository.deviceConfig,
        editor,
    ) { connection, status, telemetry, deviceConfig, ed ->
        DashboardUiState(
            connection = connection,
            deviceStatus = status,
            telemetry = telemetry,
            deviceConfig = deviceConfig,
            draft = ed.edits ?: deviceConfig ?: DeviceConfig(),
            hasChanges = ed.edits != null && ed.edits != deviceConfig && ed.edits != ed.sent,
            isSaving = ed.isSaving,
            awaitingConfirmation = ed.sent != null && ed.sent != deviceConfig,
        )
    }.combine(clock) { state, now ->
        val lastSeen = state.telemetry?.receivedAt
        state.copy(
            telemetryStale = state.deviceStatus == DeviceStatus.ONLINE &&
                lastSeen != null && now - lastSeen > STALE_AFTER_MS,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    init {
        repository.start()

        // When the ESP32 confirms a config, drop the matching local edits.
        viewModelScope.launch {
            repository.deviceConfig.filterNotNull().collect { confirmed ->
                editor.update { ed ->
                    ed.copy(
                        edits = ed.edits.takeUnless { it == confirmed },
                        sent = ed.sent.takeUnless { it == confirmed },
                    )
                }
            }
        }
    }

    fun setAuto(actuator: Actuator, auto: Boolean) =
        edit { it.with(actuator) { c -> c.copy(auto = auto) } }

    fun setManualOn(actuator: Actuator, on: Boolean) =
        edit { it.with(actuator) { c -> c.copy(manualOn = on) } }

    fun setThreshold(spec: ControlSpec, value: Float) =
        edit { it.with(spec.actuator) { c -> c.copy(threshold = spec.normalize(value)) } }

    fun restore() = editor.update { it.copy(edits = null) }

    fun save() {
        val config = uiState.value.draft
        if (editor.value.isSaving) return

        editor.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                repository.sendConfig(config)
                editor.update { it.copy(sent = config, isSaving = false) }
                _messages.send("Đã gửi cấu hình tới ESP32")
            } catch (e: Exception) {
                editor.update { it.copy(isSaving = false) }
                _messages.send("Gửi thất bại: ${e.message ?: "lỗi không xác định"}")
            }
        }
    }

    fun reconnect() = repository.start()

    override fun onCleared() {
        repository.stop()
        super.onCleared()
    }

    private fun edit(transform: (DeviceConfig) -> DeviceConfig) {
        val base = uiState.value.draft
        editor.update { it.copy(edits = transform(it.edits ?: base)) }
    }

    companion object {
        private const val STALE_AFTER_MS = 15_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartPlantApplication
                DashboardViewModel(app.container.greenhouseRepository)
            }
        }
    }
}
