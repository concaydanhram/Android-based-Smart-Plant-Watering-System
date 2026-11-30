package com.smartplant.watering.ui.dashboard

import com.smartplant.watering.data.model.ConnectionState
import com.smartplant.watering.data.model.DeviceConfig
import com.smartplant.watering.data.model.DeviceStatus
import com.smartplant.watering.data.model.Telemetry

data class DashboardUiState(
    val connection: ConnectionState = ConnectionState.Disconnected,
    val deviceStatus: DeviceStatus = DeviceStatus.UNKNOWN,
    /** True when the device says online but no telemetry arrived for a while. */
    val telemetryStale: Boolean = false,
    val telemetry: Telemetry? = null,
    /** Config the ESP32 is actually running (retained `config` topic). */
    val deviceConfig: DeviceConfig? = null,
    /** Config shown in the editor: the user's edits, or else the device config. */
    val draft: DeviceConfig = DeviceConfig(),
    /** The user changed something that has not been sent yet. */
    val hasChanges: Boolean = false,
    val isSaving: Boolean = false,
    /** Sent to the ESP32 but not confirmed on the `config` topic yet. */
    val awaitingConfirmation: Boolean = false,
) {
    val canSave: Boolean
        get() = hasChanges && !isSaving && connection == ConnectionState.Connected
}
