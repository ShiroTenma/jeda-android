package com.jeda.android.data.remote

import android.content.Context
import com.jeda.android.auth.AuthSessionManager
import com.jeda.android.BuildConfig
import com.jeda.android.auth.TokenStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Persisted server settings. The Android Keystore protects the token. */
object BackendSettings {
    private const val PREFS_NAME = "jeda_backend_settings"
    private const val KEY_HOST = "host"
    private const val KEY_PORT = "port"
    private const val KEY_TOKEN = "token"
    private const val KEY_TIMEOUT = "timeout_seconds"
    private const val KEY_HTTPS = "use_https"
    private const val KEY_LEGACY_HANDLED = "legacy_origin_handled"

    private val _config = MutableStateFlow(BackendConfig())
    val configFlow: StateFlow<BackendConfig> = _config.asStateFlow()
    val config: BackendConfig get() = _config.value

    @Synchronized
    fun init(context: Context) {
        val prefs = preferences(context)
        val saved = BackendConfig(
            host = prefs.getString(KEY_HOST, null) ?: BackendConfig.DEFAULT_HOST,
            port = prefs.getInt(KEY_PORT, BackendConfig.DEFAULT_PORT),
            token = TokenStorage.get(prefs, KEY_TOKEN).orEmpty(),
            timeoutSeconds = prefs.getInt(KEY_TIMEOUT, BackendConfig.DEFAULT_TIMEOUT_SECONDS),
            useHttps = prefs.getBoolean(KEY_HTTPS, BackendConfig().useHttps)
        )
        val replacement = legacyAppEndpointReplacement(saved, prefs.getBoolean(KEY_LEGACY_HANDLED, false))
        _config.value = if (replacement != null && AuthSessionManager.invalidateForEndpointChange(context) && persist(context, replacement)) {
            replacement
        } else if (BuildConfig.DEBUG || saved.useHttps) saved else saved.copy(useHttps = true, token = "")
    }

    @Synchronized
    fun update(context: Context, config: BackendConfig): Boolean {
        if (!BuildConfig.DEBUG || !config.useHttps || !config.isUsable) return false
        val current = _config.value
        val saved = endpointDraft(current, config.host, config.port, config.useHttps, config.token)
            .copy(timeoutSeconds = config.timeoutSeconds)
        if (!persist(context, saved)) return false
        BackendClient.invalidate(current)
        _config.value = saved
        return true
    }

    private fun persist(context: Context, saved: BackendConfig): Boolean {
        val editor = preferences(context).edit()
            .putString(KEY_HOST, saved.host)
            .putInt(KEY_PORT, saved.port)
            .putInt(KEY_TIMEOUT, saved.timeoutSeconds)
            .putBoolean(KEY_HTTPS, saved.useHttps)
            .putBoolean(KEY_LEGACY_HANDLED, true)
        return runCatching { TokenStorage.putRequired(editor, KEY_TOKEN, saved.token).commit() }.getOrDefault(false)
    }

    private fun preferences(context: Context) = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
