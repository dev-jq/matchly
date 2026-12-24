package com.nextmatchwidget.app.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import com.nextmatchwidget.app.R

/** „Dodaj do kalendarza” — otwiera aplikację kalendarza z wypełnionym wydarzeniem (bez uprawnień do kalendarza). */
object CalendarExport {
    private const val MATCH_DURATION_MS = 2 * 60 * 60 * 1000L

    fun addMatch(context: Context, homeTeam: String, awayTeam: String, startMillis: Long, competition: String) {
        val intent = Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + MATCH_DURATION_MS)
            .putExtra(CalendarContract.Events.TITLE, "$homeTeam – $awayTeam")
            .putExtra(CalendarContract.Events.DESCRIPTION, listOf(competition, "Matchly").filter { it.isNotBlank() }.joinToString(" · "))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, R.string.calendar_no_app, Toast.LENGTH_LONG).show()
        }
    }
}
