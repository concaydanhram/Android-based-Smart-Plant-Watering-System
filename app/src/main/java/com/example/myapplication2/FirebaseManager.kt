package com.example.myapplication2

import android.os.Handler
import android.os.Looper
import com.google.firebase.database.*

class FirebaseManager {

    private val database = FirebaseDatabase.getInstance(
        "https://project-2-6876f-default-rtdb.asia-southeast1.firebasedatabase.app/"
    )

    private val soilRef = database.getReference("sensor/soil")
    private val pumpRef = database.getReference("sensor/pump")
    private val controlRef = database.getReference("control")
    private val deviceRef = database.getReference("device")

    // ===== HEARTBEAT (APP STATUS) =====
    private val handler = Handler(Looper.getMainLooper())
    private var heartbeatRunnable: Runnable? = null

    // ===== QUẢN LÝ TRẠNG THÁI THIẾT BỊ (ESP32) =====
    private var isPumpOn: Boolean = false
    private var isOnline: Boolean = false
    private var lastSeen: Long = 0
    private var lastUpdateTime: Long = 0
    private val offlineThreshold = 10000L // 10 giây

    private val statusHandler = Handler(Looper.getMainLooper())
    private var statusRunnable: Runnable? = null

    // =========================
    // MOISTURE
    // =========================
    fun listenToMoisture(
        onMoistureUpdated: (Int) -> Unit,
        onError: (Exception) -> Unit
    ) {
        soilRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val value = snapshot.getValue(Int::class.java) ?: 0
                onMoistureUpdated(value)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        })
    }

    // =========================
    // DEVICE STATUS (ONLINE/OFFLINE & PUMP)
    // =========================
    fun listenToDeviceStatus(onStatusUpdated: (Boolean, Boolean) -> Unit) {

        // Pump state
        pumpRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                isPumpOn = snapshot.getValue(Boolean::class.java) ?: false
                onStatusUpdated(isOnline, isPumpOn)
            }
            override fun onCancelled(error: DatabaseError) {}
        })

        // 2. Lắng nghe nhịp tim (Heartbeat) từ ESP32
        deviceRef.child("lastSeen").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {

                val newLastSeen = snapshot.getValue(Long::class.java) ?: 0L

                if (newLastSeen != lastSeen) {
                    lastSeen = newLastSeen

                    lastUpdateTime = System.currentTimeMillis()

                    if (!isOnline) {
                        isOnline = true
                        onStatusUpdated(isOnline, isPumpOn)
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })

        // 3. Vòng lặp kiểm tra Offline chạy ngầm
        statusRunnable = object : Runnable {
            override fun run() {

                val now = System.currentTimeMillis()

                val hasNewUpdate =
                    (now - lastUpdateTime) <= offlineThreshold

                val newState = hasNewUpdate

                if (newState != isOnline) {
                    isOnline = newState
                    onStatusUpdated(isOnline, isPumpOn)
                }

                statusHandler.postDelayed(this, 1000)
            }
        }

        statusHandler.post(statusRunnable!!)
    }

    fun stopListeningDeviceStatus() {
        statusRunnable?.let { statusHandler.removeCallbacks(it) }
        statusRunnable = null
    }

    // =========================
    // SETTINGS
    // =========================
    fun listenToSettings(
        onSettingsUpdated: (Boolean, Boolean, Int) -> Unit
    ) {
        controlRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return

                val isAuto = snapshot.child("isAuto")
                    .getValue(Boolean::class.java) ?: true

                val isManual = snapshot.child("isManual")
                    .getValue(Boolean::class.java) ?: false

                val threshold = snapshot.child("threshold")
                    .getValue(Int::class.java) ?: 50

                onSettingsUpdated(isAuto, isManual, threshold)
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    // =========================
    // SAVE SETTINGS
    // =========================
    fun saveSettings(
        isAuto: Boolean,
        isManual: Boolean,
        threshold: Int,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val settings = mapOf(
            "isAuto" to isAuto,
            "isManual" to isManual,
            "threshold" to threshold
        )

        controlRef.updateChildren(settings)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onError(it) }
    }
}