package com.example.myapplication2.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface NutritionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(
        data: List<NutritionEntity>
    )

    @Query(
        """
        SELECT * FROM nutrition_table
        WHERE plant = :plant
        AND stage = :stage
        LIMIT 1
        """
    )
    suspend fun getNutrition(
        plant: String,
        stage: String
    ): NutritionEntity?
}