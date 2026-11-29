package com.funnylanguage.app.data

import androidx.work.testing.WorkManagerTestInitHelper
import com.funnylanguage.app.FunnyLanguageApp
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking

/**
 * App thật cho test: WorkManager sẵn sàng trước khi app khởi động, và chờ các việc lúc khởi động chạy xong
 * để chúng không lọt sang test khác.
 */
class TestApp : FunnyLanguageApp() {
    override fun onCreate() {
        WorkManagerTestInitHelper.initializeTestWorkManager(this)
        super.onCreate()
        val startup: List<Job> = scope.coroutineContext.job.children.toList()
        runBlocking { startup.joinAll() }
    }
}
