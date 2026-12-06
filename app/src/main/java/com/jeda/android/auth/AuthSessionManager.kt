package com.jeda.android.auth

import android.content.Context
import android.content.SharedPreferences
import com.jeda.android.data.remote.UserDto
import com.jeda.android.data.remote.BackendRepository
import com.jeda.android.data.remote.BackendSettings
import com.jeda.android.monitoring.MonitoringManager
import retrofit2.HttpException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSession(
    val isLoggedIn: Boolean,
    val token: String? = null,
    val email: String? = null,
    val name: String? = null,
    val tier: String = "FREE",
    val billingCycle: String = "none",
    val subscriptionStatus: String = "none",
    val isGuest: Boolean = false,
    val entitlementVerified: Boolean = false
) {
    val isPro: Boolean get() = isLoggedIn && !isGuest && !token.isNullOrBlank() && entitlementVerified &&
        tier == "SHIELD_PLUS" && subscriptionStatus == "active"
}

object AuthSessionManager {
    private const val PREF_NAME = "jeda_auth_prefs"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_TOKEN = "session_token"
    private const val KEY_EMAIL = "user_email"
    private const val KEY_NAME = "user_name"
    private const val KEY_TIER = "user_tier"
    private const val KEY_BILLING_CYCLE = "billing_cycle"
    private const val KEY_SUB_STATUS = "subscription_status"
    private const val KEY_IS_GUEST = "is_guest"

    private var prefs: SharedPreferences? = null
    private val _sessionFlow = MutableStateFlow(UserSession(isLoggedIn = false))
    val sessionFlow: StateFlow<UserSession> = _sessionFlow.asStateFlow()

    /** Also runs before session initialization during the legacy endpoint migration. */
    internal fun invalidateForEndpointChange(context: Context): Boolean {
        val store = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        if (store.getBoolean(KEY_IS_GUEST, false)) return true
        val committed = store.edit().clear().commit()
        if (committed) _sessionFlow.value = UserSession(isLoggedIn = false)
        return committed
    }

    fun init(context: Context) {
        val store = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs = store
        val isGuest = store.getBoolean(KEY_IS_GUEST, false)
        val token = if (isGuest) null else TokenStorage.get(store, KEY_TOKEN)
        val isLoggedIn = store.getBoolean(KEY_IS_LOGGED_IN, false) && (isGuest || !token.isNullOrBlank())
        val email = store.getString(KEY_EMAIL, null)
        val name = store.getString(KEY_NAME, null)
        val tier = store.getString(KEY_TIER, "FREE") ?: "FREE"
        val cycle = store.getString(KEY_BILLING_CYCLE, "none") ?: "none"
        val subStatus = store.getString(KEY_SUB_STATUS, "none") ?: "none"

        _sessionFlow.value = UserSession(
            isLoggedIn = isLoggedIn,
            token = token,
            email = email,
            name = name,
            tier = tier,
            billingCycle = cycle,
            subscriptionStatus = subStatus,
            isGuest = isGuest
        )
    }

    fun saveSession(token: String, user: UserDto) {
        prefs?.edit()?.let { TokenStorage.put(it, KEY_TOKEN, token) }
            ?.putBoolean(KEY_IS_LOGGED_IN, true)
            ?.putString(KEY_EMAIL, user.email)
            ?.putString(KEY_NAME, user.name)
            ?.putString(KEY_TIER, user.tier)
            ?.putString(KEY_BILLING_CYCLE, user.billingCycle)
            ?.putString(KEY_SUB_STATUS, user.subscriptionStatus)
            ?.putBoolean(KEY_IS_GUEST, false)
            ?.apply()

        _sessionFlow.value = UserSession(
            isLoggedIn = true,
            token = token,
            email = user.email,
            name = user.name,
            tier = user.tier,
            billingCycle = user.billingCycle,
            subscriptionStatus = user.subscriptionStatus,
            isGuest = false,
            entitlementVerified = true
        )
    }

    fun continueAsGuest() {
        prefs?.edit()
            ?.putBoolean(KEY_IS_LOGGED_IN, true)
            ?.remove(KEY_TOKEN)
            ?.remove("${KEY_TOKEN}_encrypted")
            ?.putString(KEY_EMAIL, "guest@local.jeda")
            ?.putString(KEY_NAME, "Anonymous Guardian")
            ?.putString(KEY_TIER, "FREE")
            ?.putString(KEY_BILLING_CYCLE, "none")
            ?.putString(KEY_SUB_STATUS, "none")
            ?.putBoolean(KEY_IS_GUEST, true)
            ?.apply()

        _sessionFlow.value = UserSession(
            isLoggedIn = true,
            token = null,
            email = "guest@local.jeda",
            name = "Anonymous Guardian",
            tier = "FREE",
            billingCycle = "none",
            subscriptionStatus = "none",
            isGuest = true
        )
    }

    fun updateSubscription(tier: String, billingCycle: String, status: String) {
        prefs?.edit()
            ?.putString(KEY_TIER, tier)
            ?.putString(KEY_BILLING_CYCLE, billingCycle)
            ?.putString(KEY_SUB_STATUS, status)
            ?.apply()

        _sessionFlow.value = _sessionFlow.value.copy(
            tier = tier,
            billingCycle = billingCycle,
            subscriptionStatus = status
        )
    }

    fun logout() {
        prefs?.edit()?.clear()?.apply()
        _sessionFlow.value = UserSession(isLoggedIn = false)
    }

    suspend fun signOut(context: Context, onLocalSignOut: () -> Unit = {}): Boolean {
        val current = _sessionFlow.value
        val config = BackendSettings.config
        MonitoringManager.stopMonitoring(context)
        logout()
        onLocalSignOut()
        val token = current.token.takeUnless { current.isGuest } ?: return true
        val result = BackendRepository.revokeSession(token, config)
        return result.isSuccess || (result.exceptionOrNull() as? HttpException)?.code() == 401
    }

    suspend fun refreshSession(context: Context) {
        val current = _sessionFlow.value
        val token = current.token.takeIf { current.isLoggedIn && !current.isGuest } ?: return
        val config = BackendSettings.config
        val result = BackendRepository.currentUser(token, config)
        if (_sessionFlow.value != current || BackendSettings.config != config) return
        result.onSuccess { saveSession(token, it) }.onFailure {
            if ((it as? HttpException)?.code() == 401) {
                MonitoringManager.stopMonitoring(context)
                logout()
            } else {
                _sessionFlow.value = current.copy(entitlementVerified = false)
            }
        }
    }
}
