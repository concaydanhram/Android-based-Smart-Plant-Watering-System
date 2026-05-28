package com.example.myapplication2

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.myapplication2.data.NutritionDatabase
import kotlinx.coroutines.launch

class NutritionActivity : AppCompatActivity() {

    private lateinit var plantSpinner: Spinner
    private lateinit var stageSpinner: Spinner
    private lateinit var recommendText: TextView
    private lateinit var applyButton: Button

    private val firebaseManager = FirebaseManager()

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_nutrition)

        plantSpinner =
            findViewById(R.id.plantSpinner)

        stageSpinner =
            findViewById(R.id.stageSpinner)

        recommendText =
            findViewById(R.id.recommendText)

        applyButton =
            findViewById(R.id.applyButton)

        val plants = listOf(
            "Tomato",
            "Lettuce",
            "Chili",
            "Cucumber"
        )

        val stages = listOf(
            "Seedling",
            "Vegetative",
            "Flowering",
            "Fruiting"
        )

        plantSpinner.adapter =
            ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                plants
            )

        stageSpinner.adapter =
            ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                stages
            )

        val listener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: android.view.View?,
                    position: Int,
                    id: Long
                ) {
                    updateRecommendation()
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

        plantSpinner.onItemSelectedListener =
            listener

        stageSpinner.onItemSelectedListener =
            listener

        updateRecommendation()

        applyButton.setOnClickListener {

            lifecycleScope.launch {

                val dao =
                    NutritionDatabase
                        .getDatabase(this@NutritionActivity)
                        .nutritionDao()

                val plant =
                    plantSpinner.selectedItem.toString()

                val stage =
                    stageSpinner.selectedItem.toString()

                val result =
                    dao.getNutrition(
                        plant,
                        stage
                    )

                val threshold =
                    result?.moisture ?: 50

                firebaseManager.saveSettings(
                    isAuto = true,
                    isManual = false,
                    threshold = threshold,

                    onSuccess = {

                        val intent = Intent()

                        intent.putExtra(
                            "plant",
                            plant
                        )

                        intent.putExtra(
                            "stage",
                            stage
                        )

                        intent.putExtra(
                            "threshold",
                            threshold
                        )

                        setResult(
                            Activity.RESULT_OK,
                            intent
                        )

                        Toast.makeText(
                            this@NutritionActivity,
                            "Applied",
                            Toast.LENGTH_SHORT
                        ).show()

                        finish()
                    },

                    onError = {

                        Toast.makeText(
                            this@NutritionActivity,
                            "Firebase Error",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }
    }

    private fun updateRecommendation() {

        lifecycleScope.launch {

            val dao =
                NutritionDatabase
                    .getDatabase(this@NutritionActivity)
                    .nutritionDao()

            val plant =
                plantSpinner.selectedItem.toString()

            val stage =
                stageSpinner.selectedItem.toString()

            val result =
                dao.getNutrition(
                    plant,
                    stage
                )

            recommendText.text =
                "Recommended Moisture: ${result?.moisture ?: 50}%"
        }
    }
}