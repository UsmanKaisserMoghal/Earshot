package com.usmankaissermoghal.earshot.app

import android.app.Application

class EarshotApp : Application() {
    // lateinit rather than by lazy: a container built on first use could be built twice if two
    // components raced to touch it from different threads before onCreate returned.
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
