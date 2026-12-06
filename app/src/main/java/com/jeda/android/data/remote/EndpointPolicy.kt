package com.jeda.android.data.remote

internal fun endpointDraft(current: BackendConfig, host: String, port: Int, https: Boolean, entered: String): BackendConfig {
    val next = current.copy(host = host.trim(), port = port, useHttps = https)
    val sameOrigin = next.baseUrl.equals(current.baseUrl, ignoreCase = true)
    val candidate = entered.trim()
    return next.copy(token = when {
        !https -> ""
        candidate.isEmpty() -> if (sameOrigin) current.token else ""
        !sameOrigin && candidate == current.token -> ""
        else -> candidate
    })
}

private val protectedRoutes = setOf("/api/analyze-behavior", "/api/analyze-frame", "/api/cognitive-message")

internal fun engineAuthorization(config: BackendConfig, path: String, existing: String?): String? =
    existing ?: if (config.useHttps && config.token.isNotBlank() && path in protectedRoutes) "Bearer ${config.token}" else null

/** Only the known pre-fix origin migrates, and only before the first explicit save. */
internal fun legacyAppEndpointReplacement(saved: BackendConfig, handled: Boolean): BackendConfig? =
    if (!handled && saved.useHttps && saved.host == "100.97.17.47" && saved.port == 8000) {
        BackendConfig(timeoutSeconds = saved.timeoutSeconds)
    } else null

internal fun defaultAppEndpoint(current: BackendConfig): BackendConfig = BackendConfig().let { defaults ->
    defaults.copy(token = current.token.takeIf { current.baseUrl.equals(defaults.baseUrl, ignoreCase = true) }.orEmpty())
}
