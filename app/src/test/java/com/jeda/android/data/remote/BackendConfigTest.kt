package com.jeda.android.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackendConfigTest {
    @Test
    fun `secure endpoint is available without allowing a host field to change the URL authority`() {
        assertEquals("https://example.test:443/", BackendConfig(host = "example.test", port = 443, useHttps = true).baseUrl)
        assertFalse(BackendConfig(host = "example.test/path").isUsable)
        assertFalse(BackendConfig(host = "user@example.test").isUsable)
    }
    @Test
    fun `defaults match the SRS D1 baseline`() {
        val config = BackendConfig()
        assertEquals(BackendConfig.DEFAULT_HOST, config.host)
        assertEquals(BackendConfig.DEFAULT_PORT, config.port)
        assertEquals(3, config.timeoutSeconds)
        assertEquals("https://${config.host}:${config.port}/", config.baseUrl)
    }

    @Test
    fun `a complete config is usable`() {
        assertTrue(BackendConfig(host = "desktop-abc123", port = 9000, token = "t").isUsable)
    }

    @Test
    fun `a blank host is unusable`() {
        assertFalse(BackendConfig(host = "   ").isUsable)
    }

    @Test
    fun `ports outside the valid range are unusable`() {
        assertFalse(BackendConfig(port = 0).isUsable)
        assertFalse(BackendConfig(port = -1).isUsable)
        assertFalse(BackendConfig(port = 70_000).isUsable)
    }

    @Test
    fun `a non positive timeout is unusable`() {
        assertFalse(BackendConfig(timeoutSeconds = 0).isUsable)
    }
}
