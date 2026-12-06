package com.jeda.android.monitoring

import org.junit.Assert.*
import org.junit.Test

class ProtectionRulesTest {
    @Test fun guardScopesStayIndependent() {
        val rules = ProtectionRules()
        assertEquals(setOf(Guard.SCROLL, Guard.VISUAL), rules.eligible("com.instagram.android", true))
        assertEquals(setOf(Guard.VISUAL), rules.eligible("com.android.chrome", true))
        assertTrue(rules.eligible("com.android.chrome", false).isEmpty())
        assertTrue(rules.eligible("com.whatsapp", true).isEmpty())
        val rows = AppSelections().with("com.instagram.android", 25, setOf(Guard.SCROLL, Guard.VISUAL))
        assertEquals(setOf(Guard.VISUAL), rows.with("com.instagram.android", 25, setOf(Guard.VISUAL)).selected("com.instagram.android", 25))
    }
}
