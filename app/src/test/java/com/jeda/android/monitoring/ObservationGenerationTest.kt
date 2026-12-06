package com.jeda.android.monitoring

import org.junit.Assert.*
import org.junit.Test

class ObservationGenerationTest {
    @Test fun `leave and return invalidates even same package`() {
        val gate = ObservationGeneration()
        gate.move("app", 0)
        val first = gate.current!!
        gate.move("app", 1)
        assertSame(first, gate.current)
        gate.move(null, 2)
        gate.move("app", 3)
        assertFalse(gate.accepts(first))
        assertEquals(3L, gate.current?.since)
        assertNotEquals(first.session, gate.current?.session)
        gate.reset()
        assertNull(gate.current)
    }
}
