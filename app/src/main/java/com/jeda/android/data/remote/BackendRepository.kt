package com.jeda.android.data.remote

import com.jeda.android.monitoring.behavior.BehavioralSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

sealed interface BackendStatus {
    data object Unknown : BackendStatus
    data object Connecting : BackendStatus
    data class Online(val service: String, val version: String) : BackendStatus
    data class Offline(val reason: String) : BackendStatus
}

/**
 * Single entry point for backend calls. Nothing above this layer knows about
 * Retrofit, OkHttp, or how the host is configured.
 *
 * Per the reliability requirements, failures are returned as values rather than
 * thrown. Monitoring never depends on the backend being reachable.
 */
object BackendRepository {
    private val _status = MutableStateFlow<BackendStatus>(BackendStatus.Unknown)
    val statusFlow: StateFlow<BackendStatus> = _status.asStateFlow()
    val status: BackendStatus get() = _status.value

    suspend fun checkHealth(config: BackendConfig): BackendStatus {
        if (!config.isUsable) {
            _status.value = BackendStatus.Offline("Backend address is incomplete")
            return _status.value
        }

        _status.value = BackendStatus.Connecting
        val result = withContext(Dispatchers.IO) {
            runCatching { BackendClient.api(config).health() }
        }

        _status.value = result.fold(
            onSuccess = { BackendStatus.Online(it.service, it.version) },
            onFailure = { BackendStatus.Offline(it.readableReason()) }
        )
        return _status.value
    }

    suspend fun analyzeBehavior(
        snapshot: BehavioralSnapshot,
        config: BackendConfig
    ): Result<BehaviorAnalysisResponse> = withContext(Dispatchers.IO) {
        if (!config.isUsable) {
            return@withContext Result.failure(
                IllegalStateException("Backend address is incomplete")
            )
        }
        runCatching { BackendClient.api(config).analyzeBehavior(snapshot) }
    }

    suspend fun analyzeFrame(
        jpegBytes: ByteArray,
        sessionId: String,
        exposureSeconds: Float,
        softInterventionCount: Int,
        hourOfDay: Int,
        config: BackendConfig
    ): Result<RrsAnalysisResponse> = withContext(Dispatchers.IO) {
        if (!com.jeda.android.BuildConfig.DEBUG || !config.useHttps || config.token.isBlank() || !com.jeda.android.auth.AuthSessionManager.sessionFlow.value.isPro) {
            return@withContext Result.failure(IllegalStateException("Visual analysis unavailable"))
        }
        if (!config.isUsable) {
            return@withContext Result.failure(
                IllegalStateException("Backend address is incomplete")
            )
        }
        runCatching {
            val reqBody = jpegBytes.toRequestBody("image/jpeg".toMediaTypeOrNull())
            val part = MultipartBody.Part.createFormData("file", "frame.jpg", reqBody)
            val sid = sessionId.toRequestBody("text/plain".toMediaTypeOrNull())
            val exp = exposureSeconds.toString().toRequestBody("text/plain".toMediaTypeOrNull())
            val soft = softInterventionCount.toString().toRequestBody("text/plain".toMediaTypeOrNull())
            val hr = hourOfDay.toString().toRequestBody("text/plain".toMediaTypeOrNull())

            BackendClient.api(config).analyzeFrame(part, sid, exp, soft, hr)
        }
    }

    suspend fun register(
        email: String,
        name: String,
        password: String,
        config: BackendConfig
    ): Result<AuthResponse> = withContext(Dispatchers.IO) {
        if (!config.isUsable) {
            return@withContext Result.failure(IllegalStateException("Backend address is incomplete"))
        }
        runCatching {
            BackendClient.api(config).register(RegisterRequest(email = email, name = name, password = password))
        }
    }

    suspend fun login(
        email: String,
        password: String,
        config: BackendConfig
    ): Result<AuthResponse> = withContext(Dispatchers.IO) {
        if (!config.isUsable) {
            return@withContext Result.failure(IllegalStateException("Backend address is incomplete"))
        }
        runCatching {
            BackendClient.api(config).login(LoginRequest(email = email, password = password))
        }
    }

    suspend fun revokeSession(token: String, config: BackendConfig): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        runCatching { BackendClient.api(config).logout("Bearer $token") }
    }

    suspend fun currentUser(token: String, config: BackendConfig): Result<UserDto> = withContext(Dispatchers.IO) {
        runCatching { BackendClient.api(config).getMe("Bearer $token") }
    }

    private suspend fun runSubscriptionCall(
        config: BackendConfig,
        block: suspend (JedaApi) -> SubscriptionResponse
    ): Result<SubscriptionResponse> = withContext(Dispatchers.IO) {
        if (!config.isUsable) {
            return@withContext Result.failure(IllegalStateException("Backend address is incomplete"))
        }
        runCatching { block(BackendClient.api(config)) }
    }

    suspend fun activateSubscription(
        token: String,
        planCycle: String,
        config: BackendConfig
    ): Result<SubscriptionResponse> = runSubscriptionCall(config) { api ->
        api.activateSubscription("Bearer $token", SubscriptionActionRequest(planCycle))
    }

    suspend fun changeSubscriptionPlan(
        token: String,
        planCycle: String,
        config: BackendConfig
    ): Result<SubscriptionResponse> = runSubscriptionCall(config) { api ->
        api.changeSubscriptionPlan("Bearer $token", SubscriptionActionRequest(planCycle))
    }

    suspend fun cancelSubscription(
        token: String,
        config: BackendConfig
    ): Result<SubscriptionResponse> = runSubscriptionCall(config) { api ->
        api.cancelSubscription("Bearer $token")
    }

    suspend fun reactivateSubscription(
        token: String,
        planCycle: String?,
        config: BackendConfig
    ): Result<SubscriptionResponse> = runSubscriptionCall(config) { api ->
        api.reactivateSubscription("Bearer $token", SubscriptionActionRequest(planCycle))
    }

    suspend fun getCognitiveMessage(
        riskLevel: String,
        config: BackendConfig
    ): String = withContext(Dispatchers.IO) {
        val fallback = when (riskLevel) {
            "HIGH" -> com.jeda.android.ui.intervention.MindfulCopy.getVisualRelapseMessage()
            "ELEVATED" -> com.jeda.android.ui.intervention.MindfulCopy.getBehavioralMessage()
            else -> "Stay mindful of your time."
        }
        if (!config.isUsable) return@withContext fallback

        runCatching {
            val req = CognitivePromptRequest(riskLevel = riskLevel)
            BackendClient.api(config).getCognitiveMessage(req).message
        }.getOrDefault(fallback)
    }

    private fun Throwable.readableReason(): String = when (this) {
        is UnknownHostException -> "Cannot resolve the backend hostname"
        is ConnectException -> "Backend refused the connection"
        is SocketTimeoutException, is InterruptedIOException -> "Backend timed out"
        else -> message?.takeIf { it.isNotBlank() } ?: "Unknown transport error"
    }
}
