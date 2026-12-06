package com.jeda.android.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector

enum class Screen(val title: String, val icon: ImageVector? = null, val parent: Screen? = null) {
    Home("Home", Icons.Rounded.Home),
    Apps("Apps", Icons.AutoMirrored.Rounded.List),
    Profile("Profile", Icons.Rounded.Person),
    Settings("Settings", parent = Profile),
    Permissions("Device permissions", parent = Settings),
    Goals("Personal goals", parent = Settings),
    Visual("Visual Guard", parent = Settings),
    About("About", parent = Settings),
    Help("Help", parent = Settings),
    Insights("Insights", parent = Profile),
    AddApps("Add apps", parent = Apps),
    AppDetail("App details", parent = Apps),
    Membership("JEDA Shield+", parent = Profile),
    Privacy("Privacy", parent = Settings),
    DeveloperSettings("Developer settings", parent = About),
    Onboarding("Onboarding"),
    PreviewSignIn("Sign in", parent = Profile),
    PreviewRegister("Create account", parent = Profile),
    QaMembership("Shield+ preview", parent = DeveloperSettings),
    QaMindful("Mindful Pause preview", parent = DeveloperSettings),
    QaExtended("Extended Pause preview", parent = DeveloperSettings);

    val internalOnly: Boolean get() = parent == DeveloperSettings || this == DeveloperSettings

    companion object {
        val tabs = listOf(Home, Apps, Profile)
    }
}
