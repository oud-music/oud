package com.metrolist.android.onboarding

import android.content.Context
import androidx.core.content.edit

class OnboardingManager(
    context: Context,
    hasLegacyInstallation: Boolean,
) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    init {
        if (hasLegacyInstallation) preferences.edit { putBoolean(KEY_COMPLETE, false) }
    }

    // Oud opens straight on the home screen: there is no onboarding flow.
    val isComplete: Boolean
        get() = true

    fun complete() {
        preferences.edit { putBoolean(KEY_COMPLETE, true) }
    }

    fun reset() {
        preferences.edit { putBoolean(KEY_COMPLETE, false) }
    }

    companion object {
        private const val PREFERENCES_NAME = "metrolist_onboarding"
        private const val KEY_COMPLETE = "completed_v1"
    }
}
