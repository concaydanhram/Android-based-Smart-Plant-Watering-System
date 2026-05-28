package com.example.myapplication2

import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private val configManager = DeviceConfigManager()
    private val firebaseManager = FirebaseManager()
    private val nutritionManager = NutritionModeManager()

    private lateinit var mainView: View
    private lateinit var gauge: ProgressBar
    private lateinit var thresholdSlider: SeekBar
    private lateinit var thresholdValue: TextView
    private lateinit var autoButton: Button
    private lateinit var manualButton: Button
    private lateinit var saveButton: Button
    private lateinit var restoreButton: Button
    private lateinit var nutritionButton: Button
    private lateinit var statusLight: ImageView
    private lateinit var statusText: TextView
    private lateinit var currentMoistureValue: TextView
    private lateinit var nutritionStatusText: TextView

    companion object {
        const val REQUEST_NUTRITION = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        initViews()
        setupListeners()

        // =========================
        // MOISTURE
        // =========================
        firebaseManager.listenToMoisture(
            onMoistureUpdated = { updateMoisture(it) },
            onError = {
                Toast.makeText(this, "Firebase Error", Toast.LENGTH_SHORT).show()
            }
        )

        // =========================
        // SETTINGS
        // =========================
        firebaseManager.listenToSettings { auto, manual, thresh ->
            configManager.syncFromFirebase(auto, manual, thresh)

            thresholdSlider.progress = configManager.threshold
            thresholdValue.text = "${configManager.threshold}%"

            updateModeUI()
            checkChanged()
        }

        // =========================
        // DEVICE STATUS (ONLINE/OFFLINE & PUMP)
        // =========================
        firebaseManager.listenToDeviceStatus { isOnline, isPumpOn ->
            if (!isOnline) {
                statusText.text = "OFFLINE"
                statusLight.setColorFilter(Color.RED)
            } else {
                if (isPumpOn) {
                    statusText.text = "Pump Running"
                    statusLight.setColorFilter(Color.parseColor("#4CAF50"))
                } else {
                    statusText.text = "Pump Off"
                    statusLight.setColorFilter(Color.parseColor("#9E9E9E"))
                }
            }
        }

        updateNutritionUI()
    }

    override fun onDestroy() {
        firebaseManager.stopListeningDeviceStatus()
        super.onDestroy()
    }

    // =========================
    // UI INIT
    // =========================
    private fun initViews() {
        mainView = findViewById(R.id.main)
        gauge = findViewById(R.id.gauge)
        thresholdSlider = findViewById(R.id.thresholdSlider)
        thresholdValue = findViewById(R.id.thresholdValue)
        autoButton = findViewById(R.id.autoButton)
        manualButton = findViewById(R.id.manualButton)
        saveButton = findViewById(R.id.saveButton)
        restoreButton = findViewById(R.id.restoreButton)
        nutritionButton = findViewById(R.id.nutritionButton)
        statusLight = findViewById(R.id.statusLight)
        statusText = findViewById(R.id.statusText)
        currentMoistureValue = findViewById(R.id.currentMoistureValue)
        nutritionStatusText = findViewById(R.id.nutritionStatusText)
    }

    // =========================
    // LISTENERS
    // =========================
    private fun setupListeners() {

        autoButton.setOnClickListener {
            nutritionManager.clear()

            configManager.isAuto = !configManager.isAuto
            if (configManager.isAuto) configManager.isManual = false

            updateModeUI()
            updateNutritionUI()
            checkChanged()
        }

        manualButton.setOnClickListener {
            nutritionManager.clear()

            configManager.isManual = !configManager.isManual
            if (configManager.isManual) configManager.isAuto = false

            updateModeUI()
            updateNutritionUI()
            checkChanged()
        }

        saveButton.setOnClickListener {
            configManager.saveChanges()

            firebaseManager.saveSettings(
                configManager.savedAuto,
                configManager.savedManual,
                configManager.savedThreshold,
                onSuccess = { Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show() },
                onError = { Toast.makeText(this, "Firebase Error", Toast.LENGTH_SHORT).show() }
            )
        }

        restoreButton.setOnClickListener {
            configManager.restoreChanges()

            thresholdSlider.progress = configManager.threshold
            thresholdValue.text = "${configManager.threshold}%"

            updateModeUI()
            checkChanged()
        }

        nutritionButton.setOnClickListener {
            val intent = Intent(this, NutritionActivity::class.java)
            startActivityForResult(intent, REQUEST_NUTRITION)
        }

        thresholdSlider.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    configManager.threshold = progress
                    thresholdValue.text = "$progress%"
                    checkChanged()
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            }
        )
    }

    // =========================
    // MOISTURE UI
    // =========================
    private fun updateMoisture(value: Int) {
        val moisture = value.coerceIn(0, 100)

        ValueAnimator.ofInt(gauge.progress, moisture).apply {
            duration = 400
            addUpdateListener {
                val v = it.animatedValue as Int
                gauge.progress = v
                currentMoistureValue.text = "$v%"
            }
            start()
        }
    }

    // =========================
    // MODE UI
    // =========================
    private fun updateModeUI() {
        autoButton.setBackgroundColor(
            if (configManager.isAuto) 0xFF4CAF50.toInt() else 0xFFFF4444.toInt()
        )

        manualButton.setBackgroundColor(
            if (configManager.isManual) 0xFF4CAF50.toInt() else 0xFFFF4444.toInt()
        )
    }

    private fun updateNutritionUI() {
        // Hàm này vẫn giữ để reset text về default khi bấm Auto/Manual thủ công
        nutritionStatusText.text = nutritionManager.getDisplayText()

        nutritionStatusText.setTextColor(
            if (nutritionManager.isNutritionMode)
                Color.parseColor("#4CAF50")
            else
                Color.parseColor("#333333")
        )
    }

    private fun checkChanged() {
        val changed = configManager.hasChanges()

        saveButton.isEnabled = changed
        restoreButton.isEnabled = changed

        saveButton.alpha = if (changed) 1f else 0.5f
        restoreButton.alpha = if (changed) 1f else 0.5f
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_NUTRITION && resultCode == RESULT_OK) {

            // Lấy dữ liệu trả về từ NutritionActivity
            val threshold = data?.getIntExtra("threshold", 50) ?: 50
            val plant = data?.getStringExtra("plant") ?: "Unknown"
            val stage = data?.getStringExtra("stage") ?: ""

            configManager.isAuto = true
            configManager.isManual = false
            configManager.threshold = threshold

            thresholdSlider.progress = threshold
            thresholdValue.text = "$threshold%"

            // Bật cờ nutritionMode nếu bạn có thiết lập biến này trong class
            // nutritionManager.isNutritionMode = true

            // Cập nhật giao diện Text hiển thị chi tiết (Tên cây - Giai đoạn - Mức %)
            nutritionStatusText.text = "Nutrition Applied: $plant - $stage ($threshold%)"
            nutritionStatusText.setTextColor(Color.parseColor("#4CAF50"))

            updateModeUI()
            checkChanged()
        }
    }
}