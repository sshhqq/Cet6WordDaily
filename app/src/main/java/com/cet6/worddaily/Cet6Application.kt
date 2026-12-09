package com.cet6.worddaily

import android.app.Application
import com.cet6.worddaily.data.StudyRepository
import com.cet6.worddaily.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 手写依赖容器：全局只有一个 [StudyRepository]，词库在启动时预热。
 */
class Cet6Application : Application() {

    lateinit var repository: StudyRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        repository = StudyRepository(
            context = this,
            dao = AppDatabase.get(this).studyRecordDao()
        )
        appScope.launch { repository.ensureBankLoaded() }
    }
}
