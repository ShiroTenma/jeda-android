package com.jeda.android.monitoring

import android.content.Context
import android.content.SharedPreferences
import com.jeda.android.monitoring.intervention.PauseKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Opt-in device history. No scores, images, account identifiers or URLs. */
internal object GuardHistory {
    data class Entry(val at: Long, val kind: PauseKind, val app: String, val id: String = "$at:$kind:$app")
    private lateinit var prefs: SharedPreferences
    private val _optIn = MutableStateFlow(false)
    val optIn = _optIn.asStateFlow()
    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries = _entries.asStateFlow()
    fun init(context: Context) {
        prefs = context.getSharedPreferences("jeda_local_history", Context.MODE_PRIVATE)
        _optIn.value = prefs.getBoolean("consent", false)
        if (_optIn.value) _entries.value = prune(prefs.getString("shown", "").orEmpty().lineSequence().mapNotNull { line ->
            val fields = line.split('|', limit = 4)
            val at = fields.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
            val kind = PauseKind.entries.firstOrNull { it.name == fields.getOrNull(1) } ?: return@mapNotNull null
            val app = fields.getOrNull(2)?.takeIf { it in TargetAppPolicy.rrsPackages } ?: return@mapNotNull null
            Entry(at, kind, app, fields.getOrNull(3) ?: "$at:$kind:$app")
        }.toList())
        persist()
    }
    fun record(kind: PauseKind, app: String) {
        if (!_optIn.value || app !in TargetAppPolicy.rrsPackages) return
        save(true, prune(_entries.value + Entry(System.currentTimeMillis(), kind, app, java.util.UUID.randomUUID().toString())))
    }
    fun setEnabled(enabled: Boolean): Boolean = save(enabled, if (enabled) _entries.value else emptyList())
    fun clear(): Boolean = save(_optIn.value, emptyList())
    private fun persist() = save(_optIn.value, _entries.value)
    private fun save(enabled: Boolean, entries: List<Entry>): Boolean {
        if (!prefs.edit().putBoolean("consent", enabled)
            .putString("shown", entries.joinToString("\n") { "${it.at}|${it.kind.name}|${it.app}|${it.id}" }).commit()) return false
        _optIn.value = enabled
        _entries.value = entries
        return true
    }
    fun day(at: Long): LocalDate = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()
    private fun prune(entries: List<Entry>) = entries.filter { it.at >= System.currentTimeMillis() - 30L * 86_400_000 }.distinctBy { it.id }.takeLast(500)
}
