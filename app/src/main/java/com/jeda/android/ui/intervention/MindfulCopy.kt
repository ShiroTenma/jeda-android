package com.jeda.android.ui.intervention

object MindfulCopy {

    val visualRelapseRealityChecks = listOf(
        "Take a breath. You can choose what to do next.",
        "Look away from the screen for a moment.",
        "Give yourself a moment before you continue.",
        "Rest your hands and take one slow breath."
    )

    // Behavioral Pacing & Doomscrolling Prompts
    val behavioralPrompts = listOf(
        "Take a breath. Do you still need to keep scrolling?",
        "Are you looking for something specific, or just scrolling out of habit?",
        "Pause for a moment. What are you looking to feel right now?",
        "Check in with yourself before you dive back in.",
        "Give your eyes a rest. Is this giving you what you actually came here for?"
    )

    fun getVisualRelapseMessage(): String {
        val index = (System.currentTimeMillis() / 1000 % visualRelapseRealityChecks.size).toInt()
        return visualRelapseRealityChecks[index]
    }

    fun getBehavioralMessage(): String {
        val index = (System.currentTimeMillis() / 1000 % behavioralPrompts.size).toInt()
        return behavioralPrompts[index]
    }
}
