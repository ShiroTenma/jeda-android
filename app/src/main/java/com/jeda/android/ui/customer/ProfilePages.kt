package com.jeda.android.ui.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jeda.android.BuildConfig
import com.jeda.android.auth.UserSession
import com.jeda.android.monitoring.GuardHistory
import com.jeda.android.monitoring.TargetAppPolicy
import com.jeda.android.monitoring.intervention.PauseKind
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

internal fun membershipStatus(session: UserSession) = when {
    !session.isLoggedIn || session.isGuest -> "JEDA Free"
    session.isPro -> "JEDA Shield+"
    !session.entitlementVerified -> "Membership unverified"
    session.subscriptionStatus == "pending" -> "Shield+ pending"
    session.subscriptionStatus == "expired" -> "Shield+ expired"
    session.subscriptionStatus in setOf("cancelled", "canceled") -> "JEDA Free · Shield+ cancelled"
    session.tier == "FREE" -> "JEDA Free"
    else -> "Shield+ not confirmed"
}

@Composable internal fun ProfilePage(modifier: Modifier, session: UserSession, settings: () -> Unit,
    insights: () -> Unit, historySetup: () -> Unit, membership: () -> Unit, account: () -> Unit, preview: CustomerPreview? = null) {
    val guest = !session.isLoggedIn || session.isGuest
    val c = MaterialTheme.colorScheme
    Page("Profile", modifier, settings = settings, compact = true) {
        SheetSurface(verticalInset = 8) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MarkBadge(Mark.Person, c.primary, Modifier.size(56.dp))
                Column(Modifier.weight(1f)) {
                    Title(if (guest) "Guest user" else session.name?.takeIf { it.isNotBlank() } ?: "Your account")
                    Note(if (preview != null) "${preview.membershipLabel} · Preview" else if (guest) "On this device · JEDA Free" else session.email ?: "Signed in")
                }
            }
            if (guest) Action(if (preview == null) "Sign in or register" else "Simulate sign-in or registration", account, neutral = true)
            else Link(if (preview == null) "Sign out" else "Sign out of preview", account)
        }
        ContentSection {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { Title("Your activity") }
                Link("View insights", insights)
            }
            ActivitySummary(ActivityPeriod.Week, historySetup)
        }
        ContentSection {
            Title("Your membership")
            MembershipCard(preview?.membershipLabel ?: membershipStatus(session), if (preview?.premium == true) "Manage membership" else if (session.isPro) "View membership" else "Explore Shield+", membership, preview?.premium == true)
        }
    }
}

@Composable private fun MembershipCard(status: String, action: String, open: () -> Unit, premium: Boolean) {
    val c = MaterialTheme.colorScheme
    SheetSurface(verticalInset = 10, premium = premium) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MarkBadge(Mark.ShieldPlus, c.secondary)
            Column(Modifier.weight(1f)) { Title(status); Note("Your current plan") }
        }
        PrefRow(Mark.Arrow, action, click = open, premium = true)
    }
}

@Composable internal fun MembershipPage(modifier: Modifier, session: UserSession, back: () -> Unit, preview: Boolean = false) {
    val c = MaterialTheme.colorScheme
    Page("Shield+", modifier, back) {
        Column(Modifier.fillMaxWidth().padding(bottom = 9.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (preview) Caption("Test preview · No membership changes")
            ShieldArt(Mark.ShieldPlus, c.secondary, size = 118.dp)
            Text("Your attention.\nYour boundaries.", style = MaterialTheme.typography.headlineMedium,
                color = c.secondary, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text("Optional content protection for the way you use your device.", color = c.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        Benefit(Mark.Eye, "Visual Guard", "Designed to notice potentially adult images in selected apps.")
        Benefit(Mark.Apps, "Beyond social media", "Visual Guard is designed for supported browsers too.")
        Benefit(Mark.Clock, "Extended Pauses", "A longer reset when Visual Guard notices a sustained visual signal.")
        SheetSurface(premium = true) { Note("Visual detection can miss content or flag safe material. Screen sharing requires separate consent.") }
        Title("Membership")
        SheetSurface {
            Title(if (preview) "Test Shield+ presentation" else membershipStatus(session))
            Note(if (preview) "This preview does not activate a plan or unlock capture." else "Plans and purchases are unavailable in this build.")
        }
    }
}

@Composable private fun Benefit(mark: Mark, label: String, body: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MarkBadge(mark, MaterialTheme.colorScheme.secondary)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) { Title(label); Note(body) }
    }
}

@Composable internal fun EmptyActivity(mark: Mark, title: String, summary: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        MarkBadge(mark, MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.SemiBold); Note(summary) }
    }
}
