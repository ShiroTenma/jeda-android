package com.jeda.android.qa.simulation

import org.junit.Assert.*
import org.junit.Test

class PreviewMembershipTest {
    @Test fun activeOnlyAfterAcceptedPurchaseAndCancelKeepsTerm() {
        val base = PreviewMembership()
        val pending = base.begin(PreviewPlan.Monthly).complete(PreviewOutcome.Pending, 5)
        assertFalse(pending.hasPreviewAccess)
        val active = pending.complete(PreviewOutcome.Success, 5)
        assertTrue(active.hasPreviewAccess)
        assertEquals(active, active.complete(PreviewOutcome.Success, 10))
        val cancelled = active.cancel()
        assertTrue(cancelled.hasPreviewAccess)
        assertEquals(active.endsAt, cancelled.endsAt)
        assertEquals(PreviewStatus.Expired, cancelled.atTime(cancelled.endsAt).status)
    }

    @Test fun failedRestoreAndDeclineNeverGrantAccess() {
        val declined = PreviewMembership().begin(PreviewPlan.Yearly).complete(PreviewOutcome.Declined, 5)
        assertFalse(declined.hasPreviewAccess)
        assertFalse(declined.restore(true, 5).hasPreviewAccess)
        assertFalse(declined.restore(false, 5).hasPreviewAccess)
        val cancelledCheckout = declined.begin(PreviewPlan.Monthly).complete(PreviewOutcome.Cancel, 5)
        assertFalse(cancelledCheckout.hasPreviewAccess)
    }
}
