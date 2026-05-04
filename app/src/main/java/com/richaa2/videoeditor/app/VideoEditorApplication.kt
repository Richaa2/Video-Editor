package com.richaa2.videoeditor.app

import android.app.Application
import com.richaa2.videoeditor.di.koinModules
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level


class VideoEditorApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger(Level.ERROR)
            androidContext(this@VideoEditorApplication)
            modules(koinModules)
        }
    }
}
