package com.nextmatchwidget.app.data

import android.content.Context

/** Czy użytkownik widział onboarding Matchly 2.0 (nowy klucz — nie zmienia istniejących ustawień). */
object OnboardingPreferences {
    private const val PREFS = "matchly_settings"
    private const val KEY_DONE = "onboarding_v2_done"

    fun isDone(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false)

    fun setDone(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply()
}
