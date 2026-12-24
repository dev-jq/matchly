package com.nextmatchwidget.app.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.nextmatchwidget.app.MainActivity
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.api.translateCompetition
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.data.TeamType
import com.nextmatchwidget.app.data.loadCustomTeams
import com.nextmatchwidget.app.data.loadTeamId
import com.nextmatchwidget.app.data.loadTeamType
import com.nextmatchwidget.app.lockscreen.NextMatchLockScreen
import com.nextmatchwidget.app.model.Match
import com.nextmatchwidget.app.model.MatchStatus
import com.nextmatchwidget.app.repository.MatchRepository
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Przypomnienie przed meczem (powiadomienie X minut przed rozpoczęciem).
 * Planowane przez WorkManager przy każdym ustaleniu najbliższego meczu drużyny
 * (obserwowanej, własnej lub pokazywanej w widgecie). Jedno zadanie na drużynę.
 */
object MatchReminders {
    const val CHANNEL_ID = "match_reminders"
    private const val PREFS = "matchly_reminders"
    val LEAD_OPTIONS = listOf(0, 15, 60, 180, 1440)

    private fun workName(teamId: Int) = "match_reminder_$teamId"

    fun schedule(context: Context, teamId: Int, match: Match?) {
        val lead = MatchPreferences.reminderMinutes(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val wm = WorkManager.getInstance(context)
        val upcoming = match != null &&
            (match.status == MatchStatus.SCHEDULED || match.status == MatchStatus.UNKNOWN)
        val start = match?.let { MatchRepository.parseUtc(it.utcDate) }
        val now = System.currentTimeMillis()
        if (lead <= 0 || !upcoming || start == null || start <= now) {
            if (prefs.contains("key_$teamId")) {
                wm.cancelUniqueWork(workName(teamId))
                prefs.edit().remove("key_$teamId").apply()
            }
            return
        }
        val key = "${match!!.id}|${match.utcDate}|$lead"
        if (prefs.getString("key_$teamId", null) == key) return   // już zaplanowane
        val fireAt = start - lead * 60_000L
        if (fireAt <= now) return   // za późno na to przypomnienie — nie wysyłamy z opóźnieniem

        wm.enqueueUniqueWork(
            workName(teamId), ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<MatchReminderWorker>()
                .setInitialDelay(fireAt - now, TimeUnit.MILLISECONDS)
                .setInputData(
                    workDataOf(
                        "key" to key,
                        "home" to match.homeTeam,
                        "away" to match.awayTeam,
                        "utc" to match.utcDate,
                        "comp" to match.competition,
                        "team" to teamId,
                    )
                )
                .build()
        )
        prefs.edit().putString("key_$teamId", key).apply()
    }

    /** Po zmianie ustawienia: przelicza przypomnienia z danych lokalnych (bez zapytań do API). */
    fun rescheduleAll(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Wymuś ponowne zaplanowanie
        val keys = prefs.all.keys.filter { it.startsWith("key_") }
        keys.forEach { k -> k.removePrefix("key_").toIntOrNull()?.let { WorkManager.getInstance(context).cancelUniqueWork(workName(it)) } }
        prefs.edit().apply { keys.forEach { remove(it) }; apply() }

        val repo = MatchRepository(context)
        val favId = loadTeamId(context)
        if (favId != -1) {
            val favType = loadTeamType(context)
            schedule(context, favId, repo.nextUpcoming(favId, favType))
        }
        loadCustomTeams(context).filter { it.id != favId || loadTeamType(context) != TeamType.CUSTOM }.forEach { team ->
            schedule(context, team.id, repo.nextUpcoming(team.id, TeamType.CUSTOM))
        }
    }

    fun ensureChannel(context: Context, ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, ctx.getString(R.string.reminder_channel_name), NotificationManager.IMPORTANCE_HIGH)
                .apply { description = ctx.getString(R.string.reminder_channel_desc) }
        )
    }

    fun localized(context: Context): Context {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale(MatchPreferences.appLanguage(context)))
        return context.createConfigurationContext(config)
    }

    /** „za 1 godz.”, „za 15 min”, „jutro” (dzień wcześniej). */
    fun leadLabel(ctx: Context, minutes: Int): String = when (minutes) {
        0 -> ctx.getString(R.string.reminder_off)
        15 -> ctx.getString(R.string.reminder_15m)
        60 -> ctx.getString(R.string.reminder_1h)
        180 -> ctx.getString(R.string.reminder_3h)
        1440 -> ctx.getString(R.string.reminder_1d)
        else -> "$minutes min"
    }
}

class MatchReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val context = applicationContext
        val key = inputData.getString("key") ?: return Result.success()
        val teamId = inputData.getInt("team", -1)
        val prefs = context.getSharedPreferences("matchly_reminders", Context.MODE_PRIVATE)
        if (prefs.getString("sent_$teamId", null) == key) return Result.success()
        if (MatchPreferences.reminderMinutes(context) <= 0 || !NextMatchLockScreen.hasPermission(context)) return Result.success()

        val ctx = MatchReminders.localized(context)
        MatchReminders.ensureChannel(context, ctx)
        val lang = MatchPreferences.appLanguage(context)
        val home = inputData.getString("home") ?: ""
        val away = inputData.getString("away") ?: ""
        val utc = inputData.getString("utc") ?: ""
        val comp = inputData.getString("comp") ?: ""
        val competition = translateCompetition(comp, lang) ?: comp
        val start = MatchRepository.parseUtc(utc) ?: return Result.success()
        val time = SimpleDateFormat("HH:mm", Locale(lang)).format(java.util.Date(start))
        val minutesLeft = ((start - System.currentTimeMillis()) / 60_000L).coerceAtLeast(0)
        val title = ctx.getString(R.string.reminder_title, "$home – $away")
        val whenText = when {
            minutesLeft >= 12 * 60 -> ctx.getString(R.string.reminder_text_day, NextMatchLockScreen.formatWhen(ctx, utc, lang))
            minutesLeft >= 60 -> ctx.getString(R.string.reminder_text_hours, (minutesLeft + 30) / 60, time)
            else -> ctx.getString(R.string.reminder_text_minutes, minutesLeft, time)
        }
        val text = listOf(whenText, competition).filter { it.isNotBlank() }.joinToString(" · ")

        val openApp = PendingIntent.getActivity(
            context, 1,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, MatchReminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_ms_sports_soccer)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(5300 + (teamId and 0xFFF), notification)
            prefs.edit().putString("sent_$teamId", key).apply()
        } catch (e: SecurityException) { }
        return Result.success()
    }
}
