package com.jeda.android.qa

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.jeda.android.canDrawOverlays
import com.jeda.android.monitoring.*
import com.jeda.android.monitoring.intervention.AppPauseCoordinator
import com.jeda.android.monitoring.intervention.PauseKind
import com.jeda.android.ui.customer.*
import com.jeda.android.ui.intervention.InterventionOverlay
import com.jeda.android.ui.theme.JEDATheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Non-exported, app-owned foreground target. Never overlays a third-party app. */
internal class QaTargetActivity : ComponentActivity() {
    private val coordinator = AppPauseCoordinator(now = SystemClock::elapsedRealtime)
    private val render = MutableStateFlow<PauseRender?>(null)
    private var work: Job? = null
    private var executed = false
    private var ownsWindow = false
    private var stopped = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) { finish(); return }
        setContent { JEDATheme {
            Page("Dedicated QA target", Modifier.background(MaterialTheme.colorScheme.background).safeDrawingPadding(), back = { finish() }) {
                Note("Internal test only. No scoring request, customer history or real entitlement changes.")
                Action("Stop and return", { finish() }, primary = true)
            }
        } }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && executed) disarm()
        if (!hasFocus || executed || stopped) return
        executed = true
        val guard = if (intent.getBooleanExtra("visual", false)) Guard.VISUAL else Guard.SCROLL
        val method = if (intent.getBooleanExtra("injected", false)) QaMethod.SCORE_INJECTION else QaMethod.DIRECT_OVERLAY
        val kind = if (guard == Guard.VISUAL) PauseKind.EXTENDED else PauseKind.MINDFUL
        val seconds = intent.getIntExtra("pause", -1)
        work = lifecycleScope.launch {
            delay(350) // Wait for the explicitly chosen target window to receive focus.
            if (stopped || !hasWindowFocus() || MonitoringManager.controller.enabled || !canDrawOverlays(this@QaTargetActivity) ||
                !MonitoringManager.unlocked() || !coordinator.offer(kind, packageName, seconds)) {
                QaEvidence.record(ProtectionEvent(EventKind.DISPLAY_FAILED, guard)); return@launch
            }
            val pause = coordinator.current() ?: return@launch
            render.value = PauseRender(pause, pause.remaining(SystemClock.elapsedRealtime()))
            ownsWindow = InterventionOverlay.show(this@QaTargetActivity, render,
                onDrawn = { if (coordinator.acknowledge(it)) QaEvidence.record(ProtectionEvent(EventKind.DISPLAYED, guard, durationSeconds = seconds)) },
                onLeave = { finish() }, onStop = { finish() }, qaLabel = method.title)
            if (!ownsWindow) { QaEvidence.record(ProtectionEvent(EventKind.DISPLAY_FAILED, guard)); disarm(); return@launch }
            while (!stopped && coordinator.current() != null && canDrawOverlays(this@QaTargetActivity) && MonitoringManager.unlocked()) {
                render.value = PauseRender(pause, pause.remaining(SystemClock.elapsedRealtime()))
                delay(100)
            }
            disarm()
        }
    }

    override fun onPause() { disarm(); super.onPause() }

    private fun disarm() {
        stopped = true
        work?.cancel(); work = null
        coordinator.clear()
        render.value = null
        if (ownsWindow) {
            ownsWindow = false
            InterventionOverlay.hide()
            QaEvidence.record(ProtectionEvent(EventKind.RELEASED))
        }
    }
}
