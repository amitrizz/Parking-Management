package com.parkingmanager

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.parkingmanager.core.common.HindiTtsManager
import com.parkingmanager.core.workers.ExpiryReconciliationWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class ParkingApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var hindiTtsManager: HindiTtsManager

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        hindiTtsManager.init()
        ExpiryReconciliationWorker.schedulePeriodic(this)
        ExpiryReconciliationWorker.triggerImmediate(this)
    }
}

