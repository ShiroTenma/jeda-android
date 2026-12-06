package com.jeda.android.ui.customer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jeda.android.ui.navigation.Screen

@Composable internal fun SettingsIndex(modifier: Modifier, back: () -> Unit, open: (Screen) -> Unit) {
    Page("Settings", modifier, back) {
        PreferenceGroup("Protection") {
            PrefRow(Mark.Leaf, "Personal goals", "Choose what you want to focus on", { open(Screen.Goals) })
            DividerLine()
            PrefRow(Mark.Phone, "Device permissions", "Manage access on this device", { open(Screen.Permissions) })
            DividerLine()
            PrefRow(Mark.Eye, "Visual Guard", "Screen analysis and consent", { open(Screen.Visual) }, premium = true)
        }
        PreferenceGroup("Privacy & support") {
            PrefRow(Mark.Lock, "Privacy & data", "Your information and history", { open(Screen.Privacy) })
            DividerLine()
            PrefRow(Mark.Help, "Help & support", "Learn how protection works", { open(Screen.Help) })
            DividerLine()
            PrefRow(Mark.Info, "About JEDA", "Version and app information", { open(Screen.About) })
        }
    }
}
