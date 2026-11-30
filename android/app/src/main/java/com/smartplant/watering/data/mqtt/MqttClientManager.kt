package com.smartplant.watering.data.mqtt

import com.smartplant.watering.data.model.ConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.eclipse.paho.client.mqttv3.IMqttActionListener
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.IMqttToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttException
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** [retained] = true means the broker replayed its stored last message, not a fresh one. */
data class IncomingMessage(val topic: String, val payload: String, val retained: Boolean)

/**
 * Thin coroutine wrapper around the Paho MQTT client.
 * Connects over TLS to EMQX, re-subscribes after every (re)connect and
 * keeps retrying the first connection until it succeeds.
 */
class MqttClientManager(
    private val settings: MqttSettings,
    private val scope: CoroutineScope,
) {
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _incoming = MutableSharedFlow<IncomingMessage>(extraBufferCapacity = 64)
    val incoming: SharedFlow<IncomingMessage> = _incoming.asSharedFlow()

    private val clientId = "android-" + UUID.randomUUID().toString().take(8)

    private var client: MqttAsyncClient? = null
    private var subscriptions: List<String> = emptyList()
    private var retryJob: Job? = null

    private val callback = object : MqttCallbackExtended {
        override fun connectComplete(reconnect: Boolean, serverURI: String?) {
            _connectionState.value = ConnectionState.Connected
            subscribeAll()
        }

        override fun connectionLost(cause: Throwable?) {
            // Automatic reconnect is enabled, Paho reconnects by itself.
            _connectionState.value = ConnectionState.Connecting
        }

        override fun messageArrived(topic: String, message: MqttMessage) {
            _incoming.tryEmit(
                IncomingMessage(topic, String(message.payload, Charsets.UTF_8), message.isRetained)
            )
        }

        override fun deliveryComplete(token: IMqttDeliveryToken?) = Unit
    }

    @Synchronized
    fun connect(topics: List<String>) {
        subscriptions = topics
        retryJob?.cancel()

        if (!settings.hasCredentials) {
            _connectionState.value = ConnectionState.Error(
                "Chưa có mqtt.username / mqtt.password trong local.properties"
            )
            return
        }

        val c = client ?: MqttAsyncClient(settings.serverUri, clientId, MemoryPersistence())
            .also {
                it.setCallback(callback)
                client = it
            }

        if (c.isConnected) return

        _connectionState.value = ConnectionState.Connecting
        try {
            c.connect(connectOptions(), null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) = Unit // see connectComplete

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    _connectionState.value = ConnectionState.Error(describe(exception))
                    scheduleRetry()
                }
            })
        } catch (e: MqttException) {
            if (e.reasonCode != MqttException.REASON_CODE_CONNECT_IN_PROGRESS.toInt()) {
                _connectionState.value = ConnectionState.Error(describe(e))
                scheduleRetry()
            }
        }
    }

    @Synchronized
    fun disconnect() {
        retryJob?.cancel()
        val c = client ?: return
        client = null
        _connectionState.value = ConnectionState.Disconnected
        scope.launch {
            runCatching {
                if (c.isConnected) c.disconnectForcibly(1_000)
                c.close()
            }
        }
    }

    suspend fun publish(topic: String, payload: String, qos: Int = 1, retained: Boolean = false) {
        val c = client?.takeIf { it.isConnected }
            ?: throw IllegalStateException("Chưa kết nối tới MQTT broker")

        suspendCancellableCoroutine { cont ->
            try {
                c.publish(
                    topic,
                    payload.toByteArray(Charsets.UTF_8),
                    qos,
                    retained,
                    null,
                    object : IMqttActionListener {
                        override fun onSuccess(asyncActionToken: IMqttToken?) {
                            if (cont.isActive) cont.resume(Unit)
                        }

                        override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                            if (cont.isActive) {
                                cont.resumeWithException(
                                    exception ?: IllegalStateException("Gửi MQTT thất bại")
                                )
                            }
                        }
                    },
                )
            } catch (e: MqttException) {
                if (cont.isActive) cont.resumeWithException(e)
            }
        }
    }

    private fun subscribeAll() {
        val c = client ?: return
        if (subscriptions.isEmpty()) return
        runCatching {
            c.subscribe(
                subscriptions.toTypedArray(),
                IntArray(subscriptions.size) { 1 },
            )
        }
    }

    private fun scheduleRetry() {
        retryJob?.cancel()
        retryJob = scope.launch {
            delay(RETRY_DELAY_MS)
            connect(subscriptions)
        }
    }

    private fun connectOptions() = MqttConnectOptions().apply {
        userName = settings.username
        password = settings.password.toCharArray()
        isCleanSession = true
        isAutomaticReconnect = true
        connectionTimeout = 15
        keepAliveInterval = 30
        mqttVersion = MqttConnectOptions.MQTT_VERSION_3_1_1
    }

    private fun describe(error: Throwable?): String =
        when ((error as? MqttException)?.reasonCode) {
            MqttException.REASON_CODE_FAILED_AUTHENTICATION.toInt(),
            MqttException.REASON_CODE_NOT_AUTHORIZED.toInt() ->
                "Sai username/password MQTT"

            MqttException.REASON_CODE_SERVER_CONNECT_ERROR.toInt() ->
                "Không kết nối được tới broker (" + (error?.cause?.message ?: "kiểm tra mạng") + ")"

            else -> error?.cause?.message ?: error?.message ?: "Lỗi kết nối MQTT"
        }

    private companion object {
        const val RETRY_DELAY_MS = 5_000L
    }
}
