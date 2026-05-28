package com.example.myapplication2.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.*

@Database(
    entities = [NutritionEntity::class],
    version = 1
)
abstract class NutritionDatabase : RoomDatabase() {

    abstract fun nutritionDao(): NutritionDao

    companion object {

        @Volatile
        private var INSTANCE: NutritionDatabase? = null

        fun getDatabase(context: Context): NutritionDatabase {

            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NutritionDatabase::class.java,
                    "nutrition_db"
                )
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)

                            // seed data
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.nutritionDao()?.insertAll(
                                    listOf(
                                        // ================= TOMATO =================
                                        NutritionEntity(plant = "Tomato", stage = "Seedling", moisture = 70),
                                        NutritionEntity(plant = "Tomato", stage = "Vegetative", moisture = 60),
                                        NutritionEntity(plant = "Tomato", stage = "Flowering", moisture = 55),
                                        NutritionEntity(plant = "Tomato", stage = "Fruiting", moisture = 65),

                                        // ================= LETTUCE (rau ăn lá - cần ẩm ổn định) =================
                                        NutritionEntity(plant = "Lettuce", stage = "Seedling", moisture = 65),
                                        NutritionEntity(plant = "Lettuce", stage = "Vegetative", moisture = 55),
                                        NutritionEntity(plant = "Lettuce", stage = "Flowering", moisture = 50),
                                        NutritionEntity(plant = "Lettuce", stage = "Fruiting", moisture = 55),

                                        // ================= CHILI =================
                                        NutritionEntity(plant = "Chili", stage = "Seedling", moisture = 60),
                                        NutritionEntity(plant = "Chili", stage = "Vegetative", moisture = 50),
                                        NutritionEntity(plant = "Chili", stage = "Flowering", moisture = 55),
                                        NutritionEntity(plant = "Chili", stage = "Fruiting", moisture = 60),

                                        // ================= CUCUMBER =================
                                        NutritionEntity(plant = "Cucumber", stage = "Seedling", moisture = 75),
                                        NutritionEntity(plant = "Cucumber", stage = "Vegetative", moisture = 65),
                                        NutritionEntity(plant = "Cucumber", stage = "Flowering", moisture = 60),
                                        NutritionEntity(plant = "Cucumber", stage = "Fruiting", moisture = 70)
                                    )
                                )
                            }
                        }
                    })
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }
}