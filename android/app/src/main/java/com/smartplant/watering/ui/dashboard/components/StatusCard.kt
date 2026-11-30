package com.smartplant.watering.ui.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.smartplant.watering.data.model.ConnectionState
import com.smartplant.watering.data.model.DeviceStatus
import com.smartplant.watering.ui.theme.OfflineColor
import com.smartplant.watering.ui.theme.OnlineColor
import com.smartplant.watering.ui.theme.PendingColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Broker connection + ESP32 online state + last update time. */
@Composable
fun StatusCard(
    connection: ConnectionState,
    deviceStatus: DeviceStatus,
    telemetryStale: Boolean,
    lastUpdate: Long?,
    lastUpdateFromBroker: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val (brokerText, brokerColor) = when (connection) {
                ConnectionState.Connected -> "Đã kết nối EMQX" to OnlineColor
                ConnectionState.Connecting -> "Đang kết nối EMQX…" to PendingColor
                ConnectionState.Disconnected -> "Chưa kết nối" to Color.Gray
                is ConnectionState.Error -> "Lỗi: ${connection.message}" to OfflineColor
            }
            StatusRow(label = "Broker", text = brokerText, color = brokerColor)

            val (deviceText, deviceColor) = when {
                connection != ConnectionState.Connected -> "Không rõ" to Color.Gray
                deviceStatus == DeviceStatus.OFFLINE -> "Ngoại tuyến" to OfflineColor
                telemetryStale -> "Không nhận được dữ liệu" to PendingColor
                deviceStatus == DeviceStatus.ONLINE -> "Trực tuyến" to OnlineColor
                else -> "Đang chờ ESP32…" to PendingColor
            }
            StatusRow(label = "ESP32", text = deviceText, color = deviceColor)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        lastUpdate == null -> "Chưa có dữ liệu"
                        lastUpdateFromBroker -> "Giá trị cuối lưu trên broker, đang chờ dữ liệu mới"
                        else -> "Cập nhật lúc ${formatTime(lastUpdate)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (connection is ConnectionState.Error) {
                    TextButton(onClick = onRetry) { Text("Thử lại") }
                }
            }
        }
    }
}

@Composable
private fun StatusRow(label: String, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(
            Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.width(64.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formatTime(millis: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(millis))
