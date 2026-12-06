package com.jeda.android.monitoring

import java.util.UUID

/** Owned by the main dispatcher. A return to the same package is a new observation. */
internal class ObservationGeneration {
    data class Stamp(val packageName: String, val since: Long, val session: String = UUID.randomUUID().toString())
    var current: Stamp? = null
        private set
    fun move(packageName: String?, now: Long): Boolean {
        if (current?.packageName == packageName) return false
        current = packageName?.let { Stamp(it, now) }
        return true
    }
    fun accepts(stamp: Stamp) = current === stamp
    fun reset() { current = null }
}
