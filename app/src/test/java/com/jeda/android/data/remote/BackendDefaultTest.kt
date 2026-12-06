package com.jeda.android.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackendDefaultTest {
    @Test fun freshInstallUsesAcademicHttpsWithoutACredential() {
        assertEquals("moonspace-lethal.taila7b121.ts.net", BackendConfig().host)
        assertEquals(443, BackendConfig().port)
        assertTrue(BackendConfig().useHttps)
        assertEquals(3, BackendConfig().timeoutSeconds)
        assertEquals("", BackendConfig().token)
    }

    @Test fun onlyTheKnownLegacyOriginIsMigratedWithoutItsCredential() {
        val old = BackendConfig("100.97.17.47", 8000, "fixture-token", timeoutSeconds = 9, useHttps = true)
        val replacement = legacyAppEndpointReplacement(old, handled = false)
        assertEquals(BackendConfig(timeoutSeconds = 9), replacement)
        assertEquals(null, legacyAppEndpointReplacement(old, handled = true))
        for (custom in listOf(old.copy(useHttps = false), old.copy(port = 443), old.copy(host = "custom.example.test"))) {
            assertEquals(null, legacyAppEndpointReplacement(custom, handled = false))
        }
    }

    @Test fun resetClearsOnlyACredentialOnADifferentOrigin() {
        val defaultsWithToken = BackendConfig(token = "fixture-token")
        assertEquals(defaultsWithToken, defaultAppEndpoint(defaultsWithToken.copy(timeoutSeconds = 9)))
        assertEquals(BackendConfig(), defaultAppEndpoint(defaultsWithToken.copy(host = "custom.example.test")))
    }
}
