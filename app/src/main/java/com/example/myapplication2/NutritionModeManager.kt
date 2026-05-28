package com.example.myapplication2

class NutritionModeManager {

    var isNutritionMode = false

    var selectedPlant = ""

    var selectedStage = ""

    var recommendedThreshold = 50

    fun activate(
        plant: String,
        stage: String,
        threshold: Int
    ) {

        isNutritionMode = true

        selectedPlant = plant

        selectedStage = stage

        recommendedThreshold = threshold
    }

    fun clear() {

        isNutritionMode = false

        selectedPlant = ""

        selectedStage = ""

        recommendedThreshold = 50
    }

    fun getDisplayText(): String {

        return if (isNutritionMode) {

            "Activated: $selectedPlant - $selectedStage ($recommendedThreshold%)"

        } else {

            "Nutrition Mode: Not Selected"
        }
    }
}