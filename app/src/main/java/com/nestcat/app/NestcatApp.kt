package com.nestcat.app

import android.app.Application
import com.nestcat.app.data.AppDatabase
import com.nestcat.app.data.AppSettings

class NestcatApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.build(this) }

    override fun onCreate() {
        super.onCreate()
        AppSettings.init(this)
    }
}
