package com.example.gcealbiology

import android.app.Activity
import android.app.Application
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import com.example.gcealbiology.repository.ExamScoreDataRepository
import com.example.gcealbiology.repository.LocalUserDataRepository
import java.util.UUID

class App: Application(), Application.ActivityLifecycleCallbacks {

    private var startedActivities = 0

    override fun onCreate() {
        super.onCreate()
        
        // Fix CursorWindow size limit for large SQLite rows
        LocalUserDataRepository.fixCursorWindowSize()

        // Initialize Repositories
        LocalUserDataRepository.initUserDataDao(this)
//        Paper2DataRepository.initPaper2(this, "paper2.json")
        ExamScoreDataRepository.init(this)

        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityStarted(activity: Activity) {
        if (startedActivities == 0) {
            // App came into foreground
            AppReminderService.recordAppLaunch(this)
        }
        startedActivities++
    }

    override fun onActivityStopped(activity: Activity) {
        startedActivities--
        if (startedActivities <= 0) {
            startedActivities = 0
            // App went into background (user stopped using the app)
            AppReminderService.recordAppLaunch(this)
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityResumed(activity: Activity) {
        AppReminderService.recordAppLaunch(this)
    }
    override fun onActivityPaused(activity: Activity) {
        AppReminderService.recordAppLaunch(this)
    }
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}

    private fun readDeviceId(): String{
        val deviceId = Settings.Secure.getString(applicationContext.contentResolver, Settings.Secure.ANDROID_ID)
        return if (deviceId.isNullOrBlank()) {
            UUID.nameUUIDFromBytes((Build.BOARD + Build.MANUFACTURER + Build.MODEL + Build.PRODUCT).toByteArray()).toString()
        }else{
            deviceId
        }
    }
}
