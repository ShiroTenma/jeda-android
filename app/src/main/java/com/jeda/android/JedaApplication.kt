package com.jeda.android

import android.app.Application
import com.jeda.android.monitoring.GuardHistory
import com.jeda.android.monitoring.GuardPreferences
import com.jeda.android.monitoring.MonitoringManager
import com.jeda.android.monitoring.TargetAppPolicy

class JedaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        TargetAppPolicy.rules.init(this)
        // Guarantees backend settings, the rolling intervention log, and the
        // coordinator exist before any component can reach for them.
        GuardPreferences.init(this)
        GuardHistory.init(this)
        MonitoringManager.init(this)
    }
}
