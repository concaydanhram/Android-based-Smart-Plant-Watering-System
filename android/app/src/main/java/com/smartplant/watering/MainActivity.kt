package com.smartplant.watering

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.smartplant.watering.ui.dashboard.DashboardRoute
import com.smartplant.watering.ui.theme.SmartPlantTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartPlantTheme {
                DashboardRoute()
            }
        }
    }
}
