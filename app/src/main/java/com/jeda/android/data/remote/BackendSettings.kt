package com.jeda.android.data.remote

import android.content.Context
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

    private val _config = MutableStateFlow(BackendConfig())
    val configFlow: StateFlow<BackendConfig> = _config.asStateFlow()
    val config: BackendConfig get() = _config.value

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _config.value = BackendConfig(
            host = prefs.getString(KEY_HOST, null) ?: BackendConfig.DEFAULT_HOST,
            port = prefs.getInt(KEY_PORT, BackendConfig.DEFAULT_PORT),
            token = TokenStorage.get(prefs, KEY_TOKEN).orEmpty(),
            timeoutSeconds = prefs.getInt(KEY_TIMEOUT, BackendConfig.DEFAULT_TIMEOUT_SECONDS),
            useHttps = !BuildConfig.DEBUG || prefs.getBoolean(KEY_HTTPS, true)
        )
    }

    fun update(context: Context, config: BackendConfig) {
        if (!BuildConfig.DEBUG) return
        val current = _config.value
        val next = config.copy(useHttps = !BuildConfig.DEBUG || config.useHttps)
        val saved = if (next.baseUrl != current.baseUrl && next.token == current.token) next.copy(token = "") else next
        val editor = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HOST, saved.host)
            .putInt(KEY_PORT, saved.port)
            .putInt(KEY_TIMEOUT, saved.timeoutSeconds)
            .putBoolean(KEY_HTTPS, saved.useHttps)
        TokenStorage.put(editor, KEY_TOKEN, saved.token).apply()
        _config.value = saved
    }
}
