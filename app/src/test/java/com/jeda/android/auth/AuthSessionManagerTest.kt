package com.jeda.android.auth

import com.jeda.android.data.remote.UserDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthSessionManagerTest {
    @Before
    fun resetSession() {
        AuthSessionManager.logout()
    }

    @Test
    fun `registered free user transitions through full subscription lifecycle`() {
        val dto = UserDto(
            id = "u1",
            email = "user@example.com",
            name = "Tester",
            tier = "FREE",
            billingCycle = "none",
            subscriptionStatus = "none",
            createdAt = 1.0
        )
        AuthSessionManager.saveSession("tok123", dto)
        assertTrue(AuthSessionManager.sessionFlow.value.isLoggedIn)
        assertFalse(AuthSessionManager.sessionFlow.value.isPro)

        // UC-14 Subscribe
        AuthSessionManager.updateSubscription("SHIELD_PLUS", "monthly", "active")
        assertTrue(AuthSessionManager.sessionFlow.value.isPro)
        assertEquals("monthly", AuthSessionManager.sessionFlow.value.billingCycle)

        // UC-15 Change plan
        AuthSessionManager.updateSubscription("SHIELD_PLUS", "annual", "active")
        assertEquals("annual", AuthSessionManager.sessionFlow.value.billingCycle)

        // UC-16 Cancel subscription
        AuthSessionManager.updateSubscription("FREE", "annual", "cancelled")
        assertFalse(AuthSessionManager.sessionFlow.value.isPro)
        assertEquals("cancelled", AuthSessionManager.sessionFlow.value.subscriptionStatus)

        // UC-17 Reactivate subscription
        AuthSessionManager.updateSubscription("SHIELD_PLUS", "annual", "active")
        assertTrue(AuthSessionManager.sessionFlow.value.isPro)
        assertEquals("active", AuthSessionManager.sessionFlow.value.subscriptionStatus)
    }

    @Test
    fun `guest mode defaults to free tier and supports logout`() {
        AuthSessionManager.continueAsGuest()
        assertTrue(AuthSessionManager.sessionFlow.value.isLoggedIn)
        assertTrue(AuthSessionManager.sessionFlow.value.isGuest)
        assertFalse(AuthSessionManager.sessionFlow.value.isPro)

        AuthSessionManager.logout()
        assertFalse(AuthSessionManager.sessionFlow.value.isLoggedIn)
    }

    @Test fun `guest and unverified cached sessions cannot unlock access`() {
        val claimed = UserSession(true, token = "fixture", tier = "SHIELD_PLUS", subscriptionStatus = "active")
        assertFalse(claimed.isPro)
        assertTrue(claimed.copy(entitlementVerified = true).isPro)
        assertFalse(claimed.copy(entitlementVerified = true, isGuest = true).isPro)
        assertFalse(claimed.copy(entitlementVerified = true, subscriptionStatus = "pending").isPro)
        assertFalse(claimed.copy(entitlementVerified = true, subscriptionStatus = "expired").isPro)
        assertFalse(claimed.copy(entitlementVerified = true, token = null).isPro)
    }
}
