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
