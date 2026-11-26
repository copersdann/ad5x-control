package com.zmod.ad5x.control

import android.app.Application
import com.zmod.ad5x.control.di.AppContainer

class AD5XApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
