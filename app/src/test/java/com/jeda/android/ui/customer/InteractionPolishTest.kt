package com.jeda.android.ui.customer

import com.jeda.android.ui.navigation.Screen
import org.junit.Assert.*
import org.junit.Test

class InteractionPolishTest {
    @Test fun allTabPairsDeriveTravelFromTheSameFractionalCursor() {
        Screen.tabs.forEachIndexed { from, _ -> Screen.tabs.forEachIndexed { to, target ->
            val mid = (from + to) / 2f
            assertEquals((to - from) * 14f, tabDisplacement(target, mid), .001f)
            assertEquals(0f, tabDisplacement(target, to.toFloat()), .001f)
        } }
        assertEquals(-21f, tabDisplacement(Screen.Home, .75f), .001f)
    }

    @Test fun previewLayerIsReplacedOnEitherSideOfModeChange() {
        assertFalse(keepRootContent(RootPage.Customer, RootPage.Preview))
        assertFalse(keepRootContent(RootPage.Preview, RootPage.Customer))
        assertTrue(keepRootContent(RootPage.SignIn, RootPage.Register))
        assertTrue(rootMotion(RootPage.Customer, RootPage.Preview).travel > 44)
    }

    @Test fun masterPreferenceAndSelectedScopeAreSeparate() {
        assertEquals(GuardConfiguration.Off, guardConfiguration(false, 2))
        assertEquals(GuardConfiguration.NoApps, guardConfiguration(true, 0))
        assertEquals(GuardConfiguration.Configured, guardConfiguration(true, 2))
    }
}
