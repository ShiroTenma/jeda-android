package com.jeda.android.ui.customer

import com.jeda.android.ui.navigation.Screen
import org.junit.Assert.*
import org.junit.Test

class CustomerMotionTest {
    @Test fun realAuthUsesDirectionalMotionInBothDirections() {
        val pairs = listOf(RootPage.Customer to RootPage.SignIn, RootPage.SignIn to RootPage.Register)
        for ((a, b) in pairs) {
            assertEquals(PageMotion(JedaMotion.Auth, 44), rootMotion(a, b))
            assertEquals(PageMotion(JedaMotion.Auth, 44, true), rootMotion(b, a))
        }
    }

    @Test fun previewModeReturnsThroughReverseMotion() {
        assertEquals(PageMotion(JedaMotion.Mode, 76), rootMotion(RootPage.Customer, RootPage.Preview))
        assertEquals(PageMotion(JedaMotion.Mode, 76, true), rootMotion(RootPage.Preview, RootPage.Customer))
    }

    @Test fun everyTabPairUsesIndicatorTimingAndIndexDirection() {
        Screen.tabs.forEachIndexed { a, from -> Screen.tabs.forEachIndexed { b, to ->
            if (a != b) assertEquals(PageMotion(JedaMotion.Tab, 28 * kotlin.math.abs(b - a), b < a), customerMotion(from, to, false))
        } }
    }

    @Test fun nestedBackAndPreviewAuthKeepDifferentDurations() {
        assertEquals(JedaMotion.Auth, customerMotion(Screen.Profile, Screen.PreviewSignIn, false).duration)
        assertEquals(PageMotion(JedaMotion.Navigation, 56, true), customerMotion(Screen.Visual, Screen.Membership, true))
    }
}
