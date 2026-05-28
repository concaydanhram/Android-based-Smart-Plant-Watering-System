package com.example.myapplication2

class DeviceConfigManager {
    var isAuto = true
    var isManual = false
    var threshold = 50

    var savedAuto = true
    var savedManual = false
    var savedThreshold = 50

    fun hasChanges(): Boolean {
        return (isAuto != savedAuto) || (isManual != savedManual) || (threshold != savedThreshold)
    }

    fun saveChanges() {
        savedAuto = isAuto
        savedManual = isManual
        savedThreshold = threshold
    }

    fun restoreChanges() {
        isAuto = savedAuto
        isManual = savedManual
        threshold = savedThreshold
    }
    fun syncFromFirebase(auto: Boolean, manual: Boolean, thresh: Int) {
        isAuto = auto
        isManual = manual
        threshold = thresh

        savedAuto = auto
        savedManual = manual
        savedThreshold = thresh
    }
}