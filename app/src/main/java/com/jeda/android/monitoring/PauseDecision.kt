package com.jeda.android.monitoring

import com.jeda.android.data.remote.BehaviorAnalysisResponse
import com.jeda.android.data.remote.RrsAnalysisResponse
import com.jeda.android.monitoring.intervention.PauseKind

/** Client response acceptance, not the server's score-to-action algorithm. */
internal data class PauseDecision(val valid: Boolean, val pauseSeconds: Int? = null) {
    companion object {
        fun scroll(response: BehaviorAnalysisResponse?): PauseDecision = when {
            response == null || !response.fds.isFinite() || response.fds !in 0.0..100.0 -> PauseDecision(false)
            response.action == "NONE" -> PauseDecision(true)
            response.requestsSoftIntervention && response.cooldownSeconds in PauseKind.MINDFUL.durations ->
                PauseDecision(true, response.cooldownSeconds)
            else -> PauseDecision(false)
        }

        fun visual(response: RrsAnalysisResponse?, exposureSeconds: Float): PauseDecision = when {
            response == null || !response.rrs.isFinite() || response.rrs !in 0.0..1.0 -> PauseDecision(false)
            response.action == "NONE" || response.action == "ELEVATED_MONITORING" -> PauseDecision(true)
            !response.requestsHardIntervention || response.durationSeconds !in PauseKind.EXTENDED.durations -> PauseDecision(false)
            exposureSeconds >= 10f -> PauseDecision(true, response.durationSeconds)
            else -> PauseDecision(true)
        }
    }
}
