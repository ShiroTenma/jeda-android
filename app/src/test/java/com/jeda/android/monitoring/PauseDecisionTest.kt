package com.jeda.android.monitoring

import com.jeda.android.data.remote.BehaviorAnalysisResponse
import com.jeda.android.data.remote.RrsAnalysisResponse
import org.junit.Assert.*
import org.junit.Test

class PauseDecisionTest {
    @Test fun fdsRejectsInvalidContractButDoesNotInventClientThreshold() {
        fun decide(score: Double, action: String, duration: Int) =
            PauseDecision.scroll(BehaviorAnalysisResponse(score, "ELEVATED", action, duration))
        assertFalse(decide(Double.NaN, "NONE", 0).valid)
        assertFalse(decide(80.0, "HARD_INTERVENTION", 60).valid)
        assertFalse(decide(40.0, "SOFT_INTERVENTION", 31).valid)
        assertEquals(8, decide(39.99, "SOFT_INTERVENTION", 8).pauseSeconds)
        assertNull(decide(100.0, "NONE", 0).pauseSeconds)
    }

    @Test fun visualClientExposureGateIsInclusive() {
        val value = RrsAnalysisResponse(.9, .9, 1.0, 1.0, .9, "HIGH", "HARD_INTERVENTION", 60, 2)
        assertNull(PauseDecision.visual(value, 9.999f).pauseSeconds)
        assertEquals(60, PauseDecision.visual(value, 10f).pauseSeconds)
        assertFalse(PauseDecision.visual(value.copy(rrs = 1.01), 10f).valid)
    }
}
