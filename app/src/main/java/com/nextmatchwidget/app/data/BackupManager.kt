package com.nextmatchwidget.app.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Kopia zapasowa (2.3.0): eksport i import pliku JSON z drużynami, meczami dodanymi ręcznie,
 * ustawieniami i własnymi grafikami. Bez cache meczów, stanu Premium i ustawień konkretnych widgetów
 * (te są przypisane do widgetów na danym telefonie).
 */
object BackupManager {
    private const val FORMAT = "matchly-backup"
    private const val VERSION = 1
    private val PREF_FILES = listOf("matchly_prefs", "matchly_settings")

    fun fileName(): String =
        "matchly-kopia-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) + ".json"

    fun export(context: Context, uri: Uri): Boolean = try {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("app_version", com.nextmatchwidget.app.BuildConfig.VERSION_NAME)
        root.put("created", System.currentTimeMillis())

        val prefs = JSONObject()
        PREF_FILES.forEach { name ->
            val entries = JSONObject()
            context.getSharedPreferences(name, Context.MODE_PRIVATE).all.forEach { (key, value) ->
                val e = JSONObject()
                when (value) {
                    is String -> { e.put("t", "s"); e.put("v", value) }
                    is Int -> { e.put("t", "i"); e.put("v", value) }
                    is Long -> { e.put("t", "l"); e.put("v", value) }
                    is Float -> { e.put("t", "f"); e.put("v", value.toDouble()) }
                    is Boolean -> { e.put("t", "b"); e.put("v", value) }
                    is Set<*> -> { e.put("t", "ss"); e.put("v", JSONArray(value.map { it.toString() })) }
                    else -> return@forEach
                }
                entries.put(key, e)
            }
            prefs.put(name, entries)
        }
        root.put("prefs", prefs)

        val logos = JSONObject()
        File(context.filesDir, "logos").listFiles()?.filter { it.isFile && it.length() < 2_000_000 }?.forEach { f ->
            logos.put(f.name, Base64.encodeToString(f.readBytes(), Base64.NO_WRAP))
        }
        root.put("logos", logos)

        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(root.toString().toByteArray(Charsets.UTF_8)) }
            ?: throw IllegalStateException("no stream")
        true
    } catch (e: Exception) { false }

    /** Zastępuje dane aplikacji danymi z kopii. Zwraca false dla niepoprawnego pliku (dane bez zmian). */
    fun import(context: Context, uri: Uri): Boolean {
        val root = try {
            val text = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() } ?: return false
            JSONObject(text)
        } catch (e: Exception) { return false }
        if (root.optString("format") != FORMAT) return false
        val prefs = root.optJSONObject("prefs") ?: return false

        return try {
            val logosDir = File(context.filesDir, "logos").also { it.mkdirs() }
            root.optJSONObject("logos")?.let { logos ->
                logos.keys().forEach { name ->
                    val safe = File(name).name   // bez ścieżek z pliku
                    File(logosDir, safe).writeBytes(Base64.decode(logos.getString(name), Base64.DEFAULT))
                }
            }
            PREF_FILES.forEach { name ->
                val entries = prefs.optJSONObject(name) ?: return@forEach
                val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
                entries.keys().forEach { key ->
                    val e = entries.getJSONObject(key)
                    when (e.optString("t")) {
                        "s" -> {
                            var v = e.getString("v")
                            // Ścieżka grafiki z innego telefonu → ten sam plik w katalogu tej aplikacji
                            if (key.startsWith("custom_logo_path_")) v = File(logosDir, File(v).name).absolutePath
                            editor.putString(key, v)
                        }
                        "i" -> editor.putInt(key, e.getInt("v"))
                        "l" -> editor.putLong(key, e.getLong("v"))
                        "f" -> editor.putFloat(key, e.getDouble("v").toFloat())
                        "b" -> editor.putBoolean(key, e.getBoolean("v"))
                        "ss" -> {
                            val arr = e.getJSONArray("v")
                            editor.putStringSet(key, (0 until arr.length()).map { arr.getString(it) }.toSet())
                        }
                    }
                }
                editor.commit()
            }
            true
        } catch (e: Exception) { false }
    }
}
