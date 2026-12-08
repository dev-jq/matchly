package com.nextmatchwidget.app.data

import android.content.Context

/** Najbliższy mecz na ekranie blokady (stałe powiadomienie). Nowy klucz — nie zmienia istniejących ustawień. */
object LockScreenPreferences {
    private const val PREFS = "matchly_settings"
    private const val KEY_ENABLED = "lockscreen_next_match"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply()
}
