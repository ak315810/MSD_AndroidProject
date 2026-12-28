package com.androidproject

import android.app.Application
import com.androidproject.di.AppContainer
import com.androidproject.di.DefaultAppContainer

class SplitFundApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}