package com.nestcat.app

import android.app.Application
import com.nestcat.app.data.AppDatabase
import com.nestcat.app.data.AppSettings
import com.nestcat.app.data.sync.SyncEngine
import com.nestcat.app.ui.editor.PaperRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class NestcatApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy { AppDatabase.build(this) }

    val syncEngine: SyncEngine by lazy { SyncEngine(this, database) }

    override fun onCreate() {
        super.onCreate()
        AppSettings.init(this)

        // 自定义稿纸注册表同步装载(表很小)
        PaperRegistry.init(database)

        appScope.launch {
            // 老数据补 syncId(幂等)
            database.entryDao().backfillSyncIds()
            // 启动后静默自动同步一次
            delay(3000)
            syncEngine.syncNow()
        }
    }
}
