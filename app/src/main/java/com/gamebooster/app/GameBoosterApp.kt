package com.gamebooster.app

import android.app.Application
import com.gamebooster.app.di.AppContainer

class GameBoosterApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
