package com.nextmatchwidget.app.data

import android.content.Context

/** Najbliższy mecz na ekranie blokady (stałe powiadomienie). Nowy klucz — nie zmienia istniejących ustawień. */
object LockScreenPreferences {
    private const val PREFS = "matchly_settings"
    private const val KEY_ENABLED = "lockscreen_next_match"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    /** Ikona na pasku stanu (domyślnie włączona — na części telefonów, np. Xiaomi, bez ikony system ukrywa też powiadomienie na blokadzie). */
    private const val KEY_STATUS_ICON = "lockscreen_status_icon"

    fun showStatusIcon(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_STATUS_ICON, true)

    fun setShowStatusIcon(context: Context, show: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_STATUS_ICON, show).apply()

    fun setEnabled(context: Context, enabled: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply()
}
