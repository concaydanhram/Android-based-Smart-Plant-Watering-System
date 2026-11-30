package com.smartplant.watering.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smartplant.watering.data.model.ActuatorConfig
import com.smartplant.watering.ui.dashboard.ControlSpec
import com.smartplant.watering.ui.theme.OnlineColor

/**
 * Settings for one actuator: auto mode with a threshold slider,
 * or manual mode with an on/off switch.
 */
@Composable
fun ControlCard(
    spec: ControlSpec,
    config: ActuatorConfig,
    deviceConfig: ActuatorConfig?,
    isRunning: Boolean?,
    onAutoChange: (Boolean) -> Unit,
    onManualChange: (Boolean) -> Unit,
    onThresholdChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                RunningChip(isRunning)
            }

            deviceConfig?.let {
                Text(
                    text = "ESP32 đang chạy: " + describe(spec, it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider()

            LabeledSwitch(
                label = "Tự động điều chỉnh",
                checked = config.auto,
                onCheckedChange = onAutoChange,
            )

            if (config.auto) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = spec.thresholdLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = spec.format(config.threshold),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = config.threshold.coerceIn(spec.range.start, spec.range.endInclusive),
                    onValueChange = onThresholdChange,
                    valueRange = spec.range,
                )
                Text(
                    text = spec.autoHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LabeledSwitch(
                    label = "Bật thủ công",
                    checked = config.manualOn,
                    onCheckedChange = onManualChange,
                )
            }
        }
    }
}

@Composable
private fun LabeledSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun RunningChip(isRunning: Boolean?) {
    val label = when (isRunning) {
        true -> "Đang bật"
        false -> "Đang tắt"
        null -> "--"
    }
    AssistChip(
        onClick = {},
        enabled = false,
        label = { Text(label) },
        colors = AssistChipDefaults.assistChipColors(
            disabledLabelColor = if (isRunning == true) {
                OnlineColor
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        ),
    )
}

private fun describe(spec: ControlSpec, config: ActuatorConfig): String =
    if (config.auto) {
        "Tự động, ngưỡng ${spec.format(config.threshold)}"
    } else {
        "Thủ công, " + if (config.manualOn) "bật" else "tắt"
    }
