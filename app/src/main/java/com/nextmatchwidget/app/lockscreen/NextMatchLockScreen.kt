package com.nextmatchwidget.app.lockscreen

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.nextmatchwidget.app.MainActivity
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.api.translateCompetition
import com.nextmatchwidget.app.data.LockScreenPreferences
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.model.Match
import com.nextmatchwidget.app.model.MatchStatus
import com.nextmatchwidget.app.repository.MatchRepository
import com.nextmatchwidget.app.repository.MatchResult
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Najbliższy mecz na ekranie blokady — stałe, ciche powiadomienie odświeżane w tle (WorkManager).
 * Działa niezależnie od widgetów (ich kod i wygląd bez zmian), korzysta z tego samego repozytorium i cache.
 * Na Androidzie 16+ prosi system o promowanie do „Live Update” (przypięta karta na blokadzie), jeśli producent to wspiera.
 */
object NextMatchLockScreen {

    // Dwa kanały: z ikoną na pasku stanu (DEFAULT) i cichy bez ikony (LOW). Ważność kanału po utworzeniu
    // kontroluje system/użytkownik, dlatego przełączamy kanał zamiast zmieniać jego ważność.
    const val CHANNEL_ID = "next_match_lockscreen"
    const val CHANNEL_ID_SILENT = "next_match_lockscreen_silent"
    private const val NOTIFICATION_ID = 4201
    private const val WORK_PERIODIC = "matchly_lockscreen_periodic"
    private const val WORK_NOW = "matchly_lockscreen_now"
    // Notification.EXTRA_REQUEST_PROMOTED_ONGOING (API 36) — stała tekstowa, żeby nie wymagać compileSdk 36
    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Włącza: zapis ustawienia, cykliczne odświeżanie co 30 min i natychmiastowe odświeżenie. */
    fun enable(context: Context) {
        LockScreenPreferences.setEnabled(context, true)
        val wm = WorkManager.getInstance(context)
        wm.enqueueUniquePeriodicWork(
            WORK_PERIODIC, ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<NextMatchWorker>(30, TimeUnit.MINUTES).build()
        )
        refreshNow(context)
    }

    fun disable(context: Context) {
        LockScreenPreferences.setEnabled(context, false)
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(WORK_PERIODIC)
        wm.cancelUniqueWork(WORK_NOW)
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    /** Jednorazowe odświeżenie (np. po zmianie drużyny lub wyjściu z aplikacji). */
    fun refreshNow(context: Context) {
        if (!LockScreenPreferences.isEnabled(context)) return
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<NextMatchWorker>().build()
        )
    }

    suspend fun update(context: Context) {
        if (!LockScreenPreferences.isEnabled(context)) return
        val match = when (val result = MatchRepository(context).getNextMyTeamMatch()) {
            is MatchResult.Success -> result.match
            is MatchResult.NoInternet -> result.cachedMatch
            else -> null
        }
        if (match == null) {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            return
        }
        post(context, match)
    }

    private fun localized(context: Context): Context {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale(MatchPreferences.appLanguage(context)))
        return context.createConfigurationContext(config)
    }

    private fun channelId(context: Context): String =
        if (LockScreenPreferences.showStatusIcon(context)) CHANNEL_ID else CHANNEL_ID_SILENT

    private fun ensureChannel(context: Context, ctx: Context): String {
        val id = channelId(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return id
        val nm = context.getSystemService(NotificationManager::class.java)
        val withIcon = id == CHANNEL_ID
        val channel = NotificationChannel(
            id,
            ctx.getString(if (withIcon) R.string.lockscreen_channel_name else R.string.lockscreen_channel_name_silent),
            if (withIcon) NotificationManager.IMPORTANCE_DEFAULT else NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = ctx.getString(R.string.lockscreen_channel_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
        // Usuń drugi kanał — razem z nim znika powiadomienie wysłane wcześniej z/bez ikony
        nm.deleteNotificationChannel(if (withIcon) CHANNEL_ID_SILENT else CHANNEL_ID)
        return id
    }

    private fun post(context: Context, match: Match) {
        if (!hasPermission(context)) return
        val ctx = localized(context)
        val channel = ensureChannel(context, ctx)
        val lang = MatchPreferences.appLanguage(context)

        val title = "${match.homeTeam} – ${match.awayTeam}"
        val competition = translateCompetition(match.competition, lang) ?: match.competition
        val whenText = when (match.status) {
            MatchStatus.LIVE, MatchStatus.PAUSED ->
                ctx.getString(R.string.lockscreen_live) + scoreSuffix(match)
            MatchStatus.FINISHED -> ctx.getString(R.string.lockscreen_finished) + scoreSuffix(match)
            MatchStatus.POSTPONED -> ctx.getString(R.string.lockscreen_postponed)
            else -> formatWhen(ctx, match.utcDate, lang)
        }
        val text = listOf(whenText, competition).filter { it.isNotBlank() }.joinToString(" · ")

        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_ms_sports_soccer)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(if (channel == CHANNEL_ID) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_LOW)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setContentIntent(openApp)
            .apply { largeIcon(context)?.let { setLargeIcon(it) } }
            .addExtras(Bundle().apply { putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true) })
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Brak zgody na powiadomienia — nic nie robimy, użytkownik włączy ją w ustawieniach
        }
    }

    /**
     * Duża ikona powiadomienia: własna grafika z Ustawień (ta sama co w widgecie Premium),
     * a gdy jej brak — logo Matchly. Mała ikona na pasku stanu musi zostać jednokolorowa (wymóg Androida).
     */
    private fun largeIcon(context: Context): android.graphics.Bitmap? = try {
        val teamId = com.nextmatchwidget.app.data.loadTeamId(context)
        val path = if (teamId != -1) MatchPreferences.getCustomLogoUri(context, teamId) else null
        path?.let { android.graphics.BitmapFactory.decodeFile(it) }
            ?: android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.matchly_logo)
    } catch (e: Exception) { null }

    private fun scoreSuffix(match: Match): String =
        if (match.homeScore != null && match.awayScore != null) " ${match.homeScore}:${match.awayScore}" else ""

    /** „dziś · 21:00”, „jutro · 18:30”, „wt., 8 gru · 21:00” — w czasie lokalnym. */
    internal fun formatWhen(ctx: Context, utcDate: String, lang: String): String {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val date = try { parser.parse(utcDate) } catch (e: Exception) { null } ?: return ""
        val locale = Locale(lang)
        val timeText = SimpleDateFormat("HH:mm", locale).format(date)
        val match = Calendar.getInstance().apply { time = date }
        val today = Calendar.getInstance()
        val dayDiff = run {
            val a = Calendar.getInstance().apply { timeInMillis = today.timeInMillis; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
            val b = Calendar.getInstance().apply { timeInMillis = match.timeInMillis; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
            ((b.timeInMillis - a.timeInMillis) / 86_400_000L).toInt()
        }
        val day = when (dayDiff) {
            0 -> ctx.getString(R.string.lockscreen_today)
            1 -> ctx.getString(R.string.lockscreen_tomorrow)
            else -> SimpleDateFormat("EEE, d MMM", locale).format(date)
        }
        return "$day · $timeText"
    }
}

class NextMatchWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            NextMatchLockScreen.update(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
