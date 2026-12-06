package com.jeda.android.monitoring

import android.content.Context
import android.content.pm.PackageManager
import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal enum class Guard { SCROLL, VISUAL }
internal data class AppSelection(val installedAt: Long, val guards: Set<Guard>)
internal data class AppSelections(val rows: Map<String, AppSelection> = emptyMap()) {
    fun selected(id: String, installedAt: Long?): Set<Guard> =
        rows[id]?.takeIf { it.installedAt == installedAt }?.guards.orEmpty()
    fun with(id: String, installedAt: Long, guards: Set<Guard>): AppSelections =
        AppSelections(if (guards.isEmpty()) rows - id else rows + (id to AppSelection(installedAt, guards)))
    fun add(ids: Set<String>, installed: Map<String, Long>, visual: Boolean): AppSelections = ids.fold(this) { state, id ->
        val time = installed[id] ?: return@fold state
        when {
            state.selected(id, time).isNotEmpty() -> state
            id in TargetAppPolicy.fdsPackages -> state.with(id, time, setOf(Guard.SCROLL))
            visual && id in TargetAppPolicy.rrsPackages -> state.with(id, time, setOf(Guard.VISUAL))
            else -> state
        }
    }
}

internal fun installIdentity(context: Context, id: String): Long? = try {
    @Suppress("DEPRECATION")
    context.packageManager.getPackageInfo(id, 0).firstInstallTime.takeIf { it > 0 }
} catch (_: PackageManager.NameNotFoundException) { null }

internal class ProtectionRules {
    private var context: Context? = null
    private var persist: (AppSelections) -> Boolean = { false }
    private val state = MutableStateFlow(AppSelections())
    val selection = state.asStateFlow()

    fun init(context: Context) {
        this.context = context.applicationContext
        val file = AtomicFile(File(context.noBackupFilesDir, "guard-selection-v22"))
        persist = { snapshot ->
            var stream: java.io.FileOutputStream? = null
            try {
                stream = file.startWrite()
                stream.write(encode(snapshot))
                file.finishWrite(stream)
                file.readFully().contentEquals(encode(snapshot))
            } catch (_: IOException) {
                stream?.let(file::failWrite)
                false
            }
        }
        state.value = try {
            AppSelections(file.readFully().decodeToString().lineSequence().mapNotNull { line ->
                val parts = line.split('|')
                val id = parts.getOrNull(0) ?: return@mapNotNull null
                val time = parts.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
                val guards = eligible(id, true).filter { it.name in parts.drop(2) }.toSet()
                if (guards.isEmpty()) null else id to AppSelection(time, guards)
            }.toMap())
        } catch (_: FileNotFoundException) {
            // Migrate only existing installs, never packages installed after the upgrade.
            @Suppress("DEPRECATION")
            val app = context.packageManager.getPackageInfo(context.packageName, 0)
            val prefs = context.getSharedPreferences("jeda_protection_rules", Context.MODE_PRIVATE)
            val legacy = prefs.getStringSet("disabled_apps", emptySet()).orEmpty()
            val initial = if (app.firstInstallTime == app.lastUpdateTime && prefs.all.isEmpty()) AppSelections() else
                AppSelections(TargetAppPolicy.rrsPackages.mapNotNull { id ->
                    val time = installIdentity(context, id)?.takeIf { it <= app.lastUpdateTime } ?: return@mapNotNull null
                    val guards = eligible(id, false).filter {
                        id !in prefs.getStringSet(it.name, legacy).orEmpty()
                    }.toSet()
                    if (guards.isEmpty()) null else id to AppSelection(time, guards)
                }.toMap())
            if (persist(initial)) initial else AppSelections()
        } catch (_: IOException) { AppSelections() }
    }

    private fun encode(snapshot: AppSelections) = snapshot.rows.toSortedMap().entries.joinToString("\n") { (id, item) ->
        "$id|${item.installedAt}|${item.guards.sorted().joinToString("|") { it.name }}"
    }.encodeToByteArray()

    private fun identity(id: String) = context?.let { installIdentity(it, id) }
    fun guards(id: String) = state.value.selected(id, identity(id))
    fun eligible(id: String, visual: Boolean): Set<Guard> = buildSet {
        if (id in TargetAppPolicy.fdsPackages) add(Guard.SCROLL)
        if (visual && id in TargetAppPolicy.rrsPackages) add(Guard.VISUAL)
    }
    @Synchronized fun add(ids: Set<String>, visual: Boolean): Set<String>? {
        val before = state.value
        val installed = ids.mapNotNull { id -> identity(id)?.let { id to it } }.toMap()
        val after = before.add(ids, installed, visual)
        return if (commit(after)) ids.filter { before.rows[it] != after.rows[it] }.toSet() else null
    }
    @Synchronized fun change(id: String, guard: Guard, enabled: Boolean, visual: Boolean): Boolean {
        val time = identity(id) ?: return false
        if (guard !in eligible(id, visual)) return false
        val prior = state.value.selected(id, time)
        return commit(state.value.with(id, time, if (enabled) prior + guard else prior - guard))
    }
    @Synchronized fun remove(id: String): Boolean = commit(AppSelections(state.value.rows - id))
    @Synchronized fun restore(id: String, prior: AppSelection, visual: Boolean): Boolean {
        if (identity(id) != prior.installedAt || guards(id).isNotEmpty()) return false
        val valid = prior.guards.intersect(eligible(id, visual))
        return valid.isNotEmpty() && commit(state.value.with(id, prior.installedAt, valid))
    }
    private fun commit(next: AppSelections): Boolean {
        if (state.value == next) return true
        if (!persist(next)) return false
        state.value = next
        return true
    }
    fun isFdsEnabled(packageName: String) = Guard.SCROLL in guards(packageName)
    fun isRrsEnabled(packageName: String) = Guard.VISUAL in guards(packageName)
}

/**
 * Explicit monitoring scopes. The two sets are deliberately different: behavioural
 * collection (FDS) is social media only, while visual sampling (RRS) also covers
 * browsers. SRS Appendix D.2 forbids browser interaction metadata from reaching the
 * behavioural score, so a single flat allowlist is not safe here.
 *
 * Private messaging, email, banking, gallery and file managers appear in neither set.
 */
object TargetAppPolicy {
    val socialApps: Map<String, String> = mapOf(
        "com.instagram.android" to "Instagram",
        "com.zhiliaoapp.musically" to "TikTok",
        "com.twitter.android" to "X (Twitter)",
        "com.facebook.katana" to "Facebook"
    )

    val browserApps: Map<String, String> = mapOf(
        "com.android.chrome" to "Chrome",
        "org.mozilla.firefox" to "Firefox",
        "com.brave.browser" to "Brave",
        "com.opera.browser" to "Opera",
        "com.UCMobile.intl" to "UC Browser"
    )

    val socialPackages: Set<String> = socialApps.keys
    val browserPackages: Set<String> = browserApps.keys
    val fdsPackages: Set<String> = socialPackages
    val rrsPackages: Set<String> = socialPackages + browserPackages
    internal val rules = ProtectionRules()

    /** Behavioural sensing scope. Social media only. */
    fun isFdsScope(packageName: String): Boolean = packageName in fdsPackages

    /** Visual sampling scope. Social media and browsers. */
    fun isRrsScope(packageName: String): Boolean = packageName in rrsPackages

    /** True if the app is monitored by any path. Not a substitute for [isFdsScope]. */
    fun isTarget(packageName: String): Boolean = isRrsScope(packageName) || isFdsScope(packageName)
}

enum class MonitoringState {
    IDLE,
    MONITORING,
    INTERVENTION,
    COOLDOWN
}
