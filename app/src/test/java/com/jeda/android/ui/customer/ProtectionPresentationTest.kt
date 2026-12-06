package com.jeda.android.ui.customer

import com.jeda.android.monitoring.Scoring
import org.junit.Assert.assertEquals
import org.junit.Test

class ProtectionPresentationTest {
    @Test fun `waiting is not active`() {
        assertEquals(HomeStage.Waiting, homeStage(true, true, true, 1, Scoring.WAITING, false, Scoring.WAITING))
    }
    @Test fun `one working guard and one failing guard is limited`() {
        assertEquals(HomeStage.Limited, homeStage(true, true, true, 1, Scoring.AVAILABLE, true, Scoring.UNAVAILABLE))
    }
    @Test fun `an enabled preference is not running`() {
        assertEquals(HomeStage.Off, homeStage(false, true, true, 1, Scoring.AVAILABLE, false, Scoring.WAITING))
    }
    @Test fun `missing permissions override scoring state`() {
        assertEquals(HomeStage.Setup, homeStage(true, false, true, 1, Scoring.AVAILABLE, false, Scoring.WAITING))
    }
}
