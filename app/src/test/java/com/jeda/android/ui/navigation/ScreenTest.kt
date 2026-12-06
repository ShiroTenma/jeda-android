package com.jeda.android.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenTest {
    @Test
    fun `only Home Apps and Profile are bottom tabs`() {
        assertEquals(listOf(Screen.Home, Screen.Apps, Screen.Profile), Screen.tabs)
        assertNull(Screen.Profile.parent)
    }

    @Test
    fun `settings sections go back to Settings then Profile`() {
        assertEquals(Screen.About, Screen.DeveloperSettings.parent)
        for (section in listOf(Screen.Permissions, Screen.Privacy, Screen.About)) {
            assertEquals(Screen.Settings, section.parent)
            assertEquals(Screen.Profile, section.parent?.parent)
        }
    }
}
