package com.example.audioplayer.di

import android.app.Application
import com.example.audioplayer.crash.CrashLog
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class AudioPlayerApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
    }
}
