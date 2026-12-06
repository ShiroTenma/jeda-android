package com.jeda.android.ui.customer

import com.jeda.android.ui.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Test

class VisualGuardSheetActionTest {
    @Test fun activePreviewOpensVisualPreferences() {
        assertEquals(Screen.Visual, visualGuardSheetAction(activePreviewMembership = true).destination)
        assertEquals("Configure Visual Guard", visualGuardSheetAction(activePreviewMembership = true).label)
    }

    @Test fun noActivePreviewLeavesExistingMembershipDestination() {
        assertEquals(Screen.Membership, visualGuardSheetAction(activePreviewMembership = false).destination)
        assertEquals("Explore Shield+", visualGuardSheetAction(activePreviewMembership = false).label)
    }
}
