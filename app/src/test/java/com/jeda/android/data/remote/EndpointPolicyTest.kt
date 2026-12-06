package com.jeda.android.data.remote

import org.junit.Assert.*
import org.junit.Test

class EndpointPolicyTest {
    private val old = BackendConfig("old.example.test", 443, "fixture-old", useHttps = true)
    @Test fun blankDraftRetainsCredentialOnlyForSameOrigin() {
        assertEquals(old.token, endpointDraft(old, old.host, old.port, true, "").token)
        assertEquals("", endpointDraft(old, "new.example.test", 443, true, "").token)
        assertEquals("", endpointDraft(old, old.host, 8000, true, "").token)
        assertEquals("", endpointDraft(old, old.host, old.port, false, "fixture-new").token)
    }
    @Test fun aNewCredentialCanBeSetForTheNewHttpsOrigin() {
        assertEquals("fixture-new", endpointDraft(old, "new.example.test", 443, true, "fixture-new").token)
        assertEquals("", endpointDraft(old, "new.example.test", 443, true, old.token).token)
    }
    @Test fun serviceCredentialIsSentOnlyToKnownScoringRoutesOverTls() {
        assertEquals("Bearer fixture-old", engineAuthorization(old, "/api/analyze-behavior", null))
        for (p in listOf("/health", "/api/auth/login", "/api/auth/register", "/api/auth/me", "/unrelated")) {
            assertNull(engineAuthorization(old, p, null))
        }
        assertEquals("Bearer account-session", engineAuthorization(old, "/api/auth/me", "Bearer account-session"))
        assertNull(engineAuthorization(old.copy(useHttps = false), "/api/analyze-behavior", null))
    }
    @Test fun credentialIsNotInConfigDebugString() {
        assertFalse(old.toString().contains(old.token))
    }
}
