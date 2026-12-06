package com.jeda.android.qa

import com.jeda.android.data.remote.BackendConfig
import kotlinx.coroutines.flow.MutableStateFlow

/** Process-local QA override. It never receives the app credential and is not saved in a Bundle. */
internal class QaEndpointSession {
    val override = MutableStateFlow<BackendConfig?>(null)

    fun current(app: BackendConfig): BackendConfig = override.value ?: app.copy(token = "")
    fun save(config: BackendConfig) { override.value = config }
    fun reset(app: BackendConfig): BackendConfig {
        override.value = null
        return current(app)
    }
}

internal val qaEndpointSession = QaEndpointSession()
