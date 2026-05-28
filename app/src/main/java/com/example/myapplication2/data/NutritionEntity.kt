package com.example.myapplication2.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "nutrition_table")
data class NutritionEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val plant: String,

    val stage: String,

    val moisture: Int
)