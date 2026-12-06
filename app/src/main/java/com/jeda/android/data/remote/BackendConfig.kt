package com.jeda.android.data.remote

/** Endpoint settings; a fresh install has an HTTPS address but no credential. */
data class BackendConfig(
    val host: String = DEFAULT_HOST,
    val port: Int = DEFAULT_PORT,
    val token: String = "",
    val timeoutSeconds: Int = DEFAULT_TIMEOUT_SECONDS,
    val useHttps: Boolean = true
) {
    val baseUrl: String get() = "${if (useHttps) "https" else "http"}://$host:$port/"

    val isUsable: Boolean
        get() = HOST_PATTERN.matches(host) && port in 1..65535 && timeoutSeconds > 0

    override fun toString(): String = "BackendConfig(host=$host, port=$port, timeoutSeconds=$timeoutSeconds, useHttps=$useHttps)"

    companion object {
        private val HOST_PATTERN = Regex("[A-Za-z0-9](?:[A-Za-z0-9.\\-]*[A-Za-z0-9])?\\.?")
        const val DEFAULT_HOST = "moonspace-lethal.taila7b121.ts.net"
        const val DEFAULT_PORT = 443
        const val DEFAULT_TIMEOUT_SECONDS = 3
    }
}
