package com.jeda.android.ui.customer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.jeda.android.auth.UserSession
import com.jeda.android.monitoring.AppSelection
import com.jeda.android.monitoring.AppSelections
import com.jeda.android.monitoring.Guard
import com.jeda.android.monitoring.GuardHistory
import java.time.Instant

/** UI-only binding. It carries no endpoint, credential, service or permission launcher. */
internal interface CustomerPreview {
    val onboarding: Boolean
    val session: UserSession
    val apps: List<InstalledApp>
    val selections: AppSelections
    val activity: PreviewActivityData
    val goals: Set<String>
    val consent: Boolean
    val ready: Boolean
    val running: Boolean
    val scrollOn: Boolean
    val premium: Boolean
    val membershipLabel: String
    val visualOn: Boolean
    fun start()
    fun stop()
    fun toggleScroll()
    fun toggleVisual()
    fun agree()
    fun mockPermissions()
    fun revoke(): Boolean
    fun setHistory(enabled: Boolean): Boolean
    fun clearHistory(): Boolean
    fun saveGoals(goals: Set<String>): Boolean
    fun add(ids: Set<String>): Set<String>
    fun change(id: String, guard: Guard, enabled: Boolean): Boolean
    fun remove(id: String): Boolean
    fun restore(id: String, prior: AppSelection): Boolean
    fun registered(value: Boolean)
    @Composable fun Membership(modifier: Modifier, back: () -> Unit, visualSetup: Boolean, home: () -> Unit)
    @Composable fun Onboarding(modifier: Modifier, done: () -> Unit)
}

internal data class PreviewActivityData(val enabled: Boolean, val entries: List<GuardHistory.Entry>,
    val anchor: Instant, val partial: Boolean)
internal val LocalPreviewActivity = staticCompositionLocalOf<PreviewActivityData?> { null }
