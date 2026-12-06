package com.jeda.android.ui.customer

import com.jeda.android.monitoring.Scoring

internal enum class GuardConfiguration { Off, NoApps, Configured }

internal fun guardConfiguration(enabled: Boolean, appCount: Int) = when {
    !enabled -> GuardConfiguration.Off
    appCount == 0 -> GuardConfiguration.NoApps
    else -> GuardConfiguration.Configured
}

internal enum class HomeStage {
    Setup, ChooseApps, Off, Waiting, Available, Limited, Unavailable
}

internal fun homeStage(started: Boolean, ready: Boolean, scrollOn: Boolean, scrollCount: Int,
                       scroll: Scoring, visualRunning: Boolean, visual: Scoring): HomeStage {
    val wantsScroll = started && scrollOn && scrollCount > 0
    val working = (wantsScroll && scroll == Scoring.AVAILABLE) || (visualRunning && visual == Scoring.AVAILABLE)
    val failed = (wantsScroll && scroll.failed()) || (visualRunning && visual.failed())
    return when {
        !ready -> HomeStage.Setup
        failed -> if (working) HomeStage.Limited else HomeStage.Unavailable
        working -> HomeStage.Available
        wantsScroll || visualRunning -> HomeStage.Waiting
        scrollCount == 0 -> HomeStage.ChooseApps
        else -> HomeStage.Off
    }
}

internal fun Scoring.failed() = this == Scoring.UNAVAILABLE || this == Scoring.DISPLAY_UNAVAILABLE
