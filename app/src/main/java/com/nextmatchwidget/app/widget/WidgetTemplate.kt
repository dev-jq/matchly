package com.nextmatchwidget.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

/**
 * Szablon wyglądu widgetów: Klasyczny (domyślny, wygląd z 1.x/2.0) albo V2.
 * Nowy klucz w ustawieniach — dotychczasowe widgety bez zmian, dopóki użytkownik nie wybierze V2.
 */
object WidgetTemplate {
    private const val PREFS = "matchly_settings"
    private const val KEY = "widget_template"
    const val CLASSIC = "classic"
    const val V2 = "v2"

    fun get(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, CLASSIC) ?: CLASSIC

    fun isV2(context: Context): Boolean = get(context) == V2

    fun set(context: Context, template: String) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, template).apply()

    /** Przerysowuje wszystkie widgety (po zmianie szablonu). */
    suspend fun updateAllWidgets(context: Context) {
        MatchWidget().updateAll(context)
        MatchWidgetSmall().updateAll(context)
        MatchWidgetLarge().updateAll(context)
    }
}
