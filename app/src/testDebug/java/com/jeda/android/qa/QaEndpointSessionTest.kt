package com.jeda.android.qa

import com.jeda.android.data.remote.BackendConfig
import org.junit.Assert.*
import org.junit.Test

class QaEndpointSessionTest {
    @Test fun reenteringDoesNotReseedTheTemporaryDraftOrChangeTheAppAddress() {
        val app = BackendConfig("app.example.test", 443, "app-fixture", useHttps = true)
        val qa = QaEndpointSession()
        assertEquals(app.copy(token = ""), qa.current(app))
        val temporary = app.copy(host = "qa.example.test", token = "qa-fixture")
        qa.save(temporary)
        repeat(10) { assertEquals(temporary, qa.current(app)) }
        assertEquals(app.copy(token = ""), qa.reset(app))
        assertEquals("app-fixture", app.token)
    }
}
