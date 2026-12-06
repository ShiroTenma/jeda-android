package com.jeda.android.monitoring

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal object GuardPreferences {
    private lateinit var prefs: android.content.SharedPreferences
    private val _activityConsent = MutableStateFlow(false)
    val activityConsent = _activityConsent.asStateFlow()
    private val _goals = MutableStateFlow<Set<String>>(emptySet())
    val goals = _goals.asStateFlow()
    fun init(context: Context) {
        prefs = context.getSharedPreferences("jeda_customer_preferences", Context.MODE_PRIVATE)
        _activityConsent.value = prefs.getBoolean("activity_consent_v2", false)
        _goals.value = prefs.getStringSet("goals", emptySet()).orEmpty().toSet()
    }
    fun activityConsent(value: Boolean): Boolean {
        if (!value) _activityConsent.value = false // Revocation fails closed in this process.
        if (!prefs.edit().putBoolean("activity_consent_v2", value).commit()) return false
        _activityConsent.value = value
        return true
    }
    fun saveGoals(values: Set<String>): Boolean {
        if (!prefs.edit().putStringSet("goals", values.toSet()).commit()) return false
        _goals.value = values.toSet()
        return true
    }
}
