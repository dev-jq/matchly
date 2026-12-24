package com.nextmatchwidget.app.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Prosty parser plików kalendarza .ics (iCalendar) na potrzeby importu terminarza.
 * Obsługuje VEVENT z DTSTART w UTC („…Z”), ze strefą (TZID=…) i bez strefy (czas lokalny).
 * Wydarzenia bez godziny (całodniowe) są pomijane.
 */
object IcsParser {

    data class Event(
        val summary: String,
        val startMillis: Long,
        val categories: String,
        val description: String,
    )

    data class ParsedMatch(
        val homeTeam: String,
        val awayTeam: String,
        val date: String,        // yyyy-MM-dd (czas lokalny urządzenia)
        val time: String,        // HH:mm
        val competition: String,
        val startMillis: Long,
    )

    /** Rozbija tekst pliku na wydarzenia. */
    fun parseEvents(text: String): List<Event> {
        // Zawijanie linii (RFC 5545): linia zaczynająca się od spacji/tabulatora to kontynuacja
        val lines = mutableListOf<String>()
        text.replace("\r\n", "\n").replace('\r', '\n').split('\n').forEach { raw ->
            if ((raw.startsWith(" ") || raw.startsWith("\t")) && lines.isNotEmpty()) {
                lines[lines.lastIndex] = lines.last() + raw.substring(1)
            } else lines += raw
        }

        val events = mutableListOf<Event>()
        var inEvent = false
        var summary = ""; var categories = ""; var description = ""; var start: Long? = null
        for (line in lines) {
            when {
                line.equals("BEGIN:VEVENT", ignoreCase = true) -> {
                    inEvent = true; summary = ""; categories = ""; description = ""; start = null
                }
                line.equals("END:VEVENT", ignoreCase = true) -> {
                    if (inEvent && start != null && summary.isNotBlank()) {
                        events += Event(summary.trim(), start!!, categories.trim(), description.trim())
                    }
                    inEvent = false
                }
                inEvent -> {
                    val colon = line.indexOf(':')
                    if (colon <= 0) continue
                    val head = line.substring(0, colon)
                    val value = line.substring(colon + 1)
                    val name = head.substringBefore(';').uppercase()
                    val params = head.substringAfter(';', "")
                    when (name) {
                        "SUMMARY" -> summary = unescape(value)
                        "CATEGORIES" -> categories = unescape(value).split(',').firstOrNull().orEmpty()
                        "DESCRIPTION" -> description = unescape(value)
                        "DTSTART" -> start = parseDate(value.trim(), params)
                    }
                }
            }
        }
        return events
    }

    /** Wydarzenia → mecze (gospodarz – gość). Wydarzenia, których nie da się podzielić na dwie drużyny, są pomijane. */
    fun toMatches(events: List<Event>, defaultCompetition: String, tz: TimeZone = TimeZone.getDefault()): List<ParsedMatch> {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val timeFmt = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = tz }
        return events.mapNotNull { e ->
            val (teams, bracket) = splitBracket(e.summary)
            val (home, away) = splitTeams(teams) ?: return@mapNotNull null
            val date = java.util.Date(e.startMillis)
            ParsedMatch(
                homeTeam = home,
                awayTeam = away,
                date = dateFmt.format(date),
                time = timeFmt.format(date),
                competition = e.categories.ifBlank { bracket ?: defaultCompetition },
                startMillis = e.startMillis
            )
        }
    }

    private val SEPARATORS = listOf(" vs. ", " vs ", " VS ", " v ", " – ", " — ", " - ")

    /** „Odra Opole - Wisła Kraków” → para nazw; pomija wynik w środku („2 - 1”) i ozdobniki na początku. */
    fun splitTeams(summary: String): Pair<String, String>? {
        val clean = summary.trim().trimStart { !it.isLetterOrDigit() }.trim()
        // Z wynikiem: „Odra Opole 2 - 1 Wisła Kraków”
        Regex("""^(.*\D)\s+\d+\s*[-–:]\s*\d+\s+(\D.*)$""").find(clean)?.let {
            return it.groupValues[1].trim() to it.groupValues[2].trim()
        }
        for (sep in SEPARATORS) {
            val idx = clean.indexOf(sep)
            if (idx > 0) {
                val home = clean.substring(0, idx).trim()
                val away = clean.substring(idx + sep.length).trim()
                if (home.isNotEmpty() && away.isNotEmpty()) return home to away
            }
        }
        return null
    }

    /** „Odra - Wisła (1 Liga)” → („Odra - Wisła”, „1 Liga”). */
    private fun splitBracket(summary: String): Pair<String, String?> {
        val m = Regex("""^(.*?)\s*[(\[]([^)\]]+)[)\]]\s*$""").find(summary) ?: return summary to null
        return m.groupValues[1] to m.groupValues[2].trim()
    }

    private fun unescape(v: String) = v
        .replace("\\n", " ").replace("\\N", " ")
        .replace("\\,", ",").replace("\\;", ";").replace("\\\\", "\\")

    /** DTSTART → milisekundy; null dla wydarzeń całodniowych. */
    fun parseDate(value: String, params: String): Long? {
        if (params.contains("VALUE=DATE", ignoreCase = true) && !params.contains("DATE-TIME", ignoreCase = true)) return null
        if (value.length < 15 || value[8] != 'T') return null
        val utc = value.endsWith("Z")
        val tzid = Regex("TZID=([^;:]+)", RegexOption.IGNORE_CASE).find(params)?.groupValues?.get(1)?.trim('"')
        val zone = when {
            utc -> TimeZone.getTimeZone("UTC")
            tzid != null -> TimeZone.getTimeZone(tzid)
            else -> TimeZone.getDefault()
        }
        return try {
            val cal = Calendar.getInstance(zone).apply {
                clear()
                set(
                    value.substring(0, 4).toInt(), value.substring(4, 6).toInt() - 1, value.substring(6, 8).toInt(),
                    value.substring(9, 11).toInt(), value.substring(11, 13).toInt(), value.substring(13, 15).toInt()
                )
            }
            cal.timeInMillis
        } catch (e: Exception) { null }
    }
}
