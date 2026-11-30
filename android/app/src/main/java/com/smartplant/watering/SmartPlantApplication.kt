package com.smartplant.watering

import android.app.Application
import com.smartplant.watering.di.AppContainer

class SmartPlantApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer()
    }
}
