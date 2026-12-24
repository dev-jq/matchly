package com.nextmatchwidget.app.data

import android.content.Context
import android.net.Uri
import java.io.File

object MatchPreferences {

    private const val PREFS = "matchly_settings"
    private const val PREFS_PREMIUM = "matchly_premium"

    // ── Ustawienia podstawowe ─────────────────────────────────

    fun showLogo(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("show_logo", true)

    fun setShowLogo(context: Context, value: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean("show_logo", value).apply()

    fun showTvChannel(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("show_tv", true)

    fun setShowTvChannel(context: Context, value: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean("show_tv", value).apply()

    fun showVenue(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("show_venue", true)

    fun setShowVenue(context: Context, value: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean("show_venue", value).apply()

    fun use24h(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("use_24h", true)

    fun setUse24h(context: Context, value: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean("use_24h", value).apply()

    fun bgTransparency(context: Context): Float =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getFloat("bg_alpha", 0.85f)

    fun setBgTransparency(context: Context, value: Float) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putFloat("bg_alpha", value).apply()

    fun appLanguage(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("language", "pl") ?: "pl"

    fun setAppLanguage(context: Context, value: String) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("language", value).apply()

    // ── Premium ───────────────────────────────────────────────
    // Po integracji Google Play Billing zastąpić weryfikacją zakupu

    fun isPremium(context: Context): Boolean {
        // Debug — zawsze premium (BuildConfig.FORCE_PREMIUM = true)
        if (com.nextmatchwidget.app.BuildConfig.FORCE_PREMIUM) return true
        return context.getSharedPreferences(PREFS_PREMIUM, Context.MODE_PRIVATE)
            .getBoolean("is_premium", false)
    }

    fun setPremium(context: Context, value: Boolean) =
        context.getSharedPreferences(PREFS_PREMIUM, Context.MODE_PRIVATE)
            .edit().putBoolean("is_premium", value).apply()

    // Sprawdza tylko stan z Google Play (bez FORCE_PREMIUM) — używana przez BillingManager
    fun isPremiumFromStore(context: Context): Boolean =
        context.getSharedPreferences(PREFS_PREMIUM, Context.MODE_PRIVATE)
            .getBoolean("is_premium", false)

    fun maxTeams(context: Context): Int = if (isPremium(context)) 50 else 1
    /** Limit własnych drużyn: Free 1, Premium 5. */
    fun maxCustomTeams(context: Context): Int = if (isPremium(context)) 5 else 1
    fun maxCustomMatches(context: Context): Int = if (isPremium(context)) 50 else 5

    // ── Własna grafika (widget 4x2 Premium) ──────────────────
    // WAŻNE: Przechowujemy absolutną ścieżkę pliku (filesDir),
    // NIE content:// URI — Glance nie może czytać content URI

    fun getCustomLogoUri(context: Context, teamId: Int): String? {
        val path = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("custom_logo_path_$teamId", null) ?: return null
        // Sprawdź czy plik nadal istnieje
        return if (File(path).exists()) path else null
    }

    // Kopiuje plik do wewnętrznego storage, zwraca lokalną ścieżkę
    fun saveCustomLogoFromUri(context: Context, teamId: Int, uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val dir = File(context.filesDir, "logos").also { it.mkdirs() }
            val file = File(dir, "logo_$teamId.png")
            file.outputStream().use { output -> inputStream.copyTo(output) }
            inputStream.close()
            val path = file.absolutePath
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString("custom_logo_path_$teamId", path).apply()
            path
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun clearCustomLogo(context: Context, teamId: Int) {
        val path = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("custom_logo_path_$teamId", null)
        path?.let { File(it).delete() }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove("custom_logo_path_$teamId").apply()
    }

    // Stara metoda — zachowana dla kompatybilności wstecznej
    // Używana przez widget gdy nie ma jeszcze nowej ścieżki
    fun setCustomLogoUri(context: Context, teamId: Int, uri: String) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("custom_logo_$teamId", uri).apply()

    // ── Wyświetlana nazwa drużyny (Premium) ───────────────────

    fun getCustomDisplayName(context: Context, teamId: Int): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("display_name_$teamId", null)

    fun setCustomDisplayName(context: Context, teamId: Int, name: String) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("display_name_$teamId", name).apply()

    // ── Ikona wyjazdu ─────────────────────────────────────────────
    enum class AwayIcon { PLANE, BUS, CAR }

    fun getAwayIcon(context: Context): AwayIcon {
        val name = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("away_icon", AwayIcon.PLANE.name) ?: AwayIcon.PLANE.name
        return try { AwayIcon.valueOf(name) } catch (e: Exception) { AwayIcon.PLANE }
    }

    fun setAwayIcon(context: Context, icon: AwayIcon) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("away_icon", icon.name).apply()

    // Kolor tła widgetu (Premium)
    fun getWidgetBgColor(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt("widget_bg_color", android.graphics.Color.argb(220, 0x0D, 0x0D, 0x2B))

    fun setWidgetBgColor(context: Context, color: Int) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt("widget_bg_color", color).apply()

    // ── Przypomnienie przed meczem ───────────────────────────
    /** Minuty przed rozpoczęciem: 0 = wyłączone; domyślnie 60. */
    fun reminderMinutes(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("reminder_minutes", 60)

    fun setReminderMinutes(context: Context, minutes: Int) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt("reminder_minutes", minutes).apply()

}
