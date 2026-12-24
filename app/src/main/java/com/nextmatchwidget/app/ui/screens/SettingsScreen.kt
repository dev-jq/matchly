package com.nextmatchwidget.app.ui.screens

import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.nextmatchwidget.app.R
import kotlinx.coroutines.launch
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.data.MatchPreferences.AwayIcon
import com.nextmatchwidget.app.data.loadTeamId
import com.nextmatchwidget.app.data.LockScreenPreferences
import com.nextmatchwidget.app.lockscreen.NextMatchLockScreen
import com.nextmatchwidget.app.ui.components.*
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyIcons
import com.nextmatchwidget.app.ui.theme.MatchlyRadius
import com.nextmatchwidget.app.ui.theme.MatchlySpacing

// Ustawienia aplikacji i konfiguracja widgetów (Matchly 2.0).
// Zmieniamy wyłącznie ten ekran. Klucze i wartości zapisywane dla widgetów są takie same jak w 1.0.

/** Kolory tła widgetu — wartości ARGB zapisywane w ustawieniach (nie zmieniać: czyta je widget). */
internal val WIDGET_BG_COLORS = listOf(
    android.graphics.Color.argb(220, 0x0D, 0x0D, 0x2B) to R.string.settings_color_navy,
    android.graphics.Color.argb(220, 0x1A, 0x1A, 0x1A) to R.string.settings_color_black,
    android.graphics.Color.argb(220, 0x0D, 0x2B, 0x0D) to R.string.settings_color_green,
    android.graphics.Color.argb(220, 0x2B, 0x0D, 0x0D) to R.string.settings_color_burgundy,
    android.graphics.Color.argb(220, 0x2B, 0x1A, 0x00) to R.string.settings_color_brown,
    android.graphics.Color.argb(220, 0x00, 0x1A, 0x2B) to R.string.settings_color_petrol,
)

@Composable
fun SettingsScreen(onMenuToggle: () -> Unit = {}, onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    val isPremium = MatchPreferences.isPremium(context)
    var showLogo by remember { mutableStateOf(MatchPreferences.showLogo(context)) }
    var showTv by remember { mutableStateOf(MatchPreferences.showTvChannel(context)) }
    var showVenue by remember { mutableStateOf(MatchPreferences.showVenue(context)) }
    var use24h by remember { mutableStateOf(MatchPreferences.use24h(context)) }
    var awayIconPref by remember { mutableStateOf(MatchPreferences.getAwayIcon(context)) }
    var bgAlpha by remember { mutableStateOf(MatchPreferences.bgTransparency(context)) }
    var language by remember { mutableStateOf(MatchPreferences.appLanguage(context)) }
    var selectedColor by remember { mutableStateOf(MatchPreferences.getWidgetBgColor(context)) }
    var savedTick by remember { mutableIntStateOf(0) }
    val markSaved = { savedTick++ }

    // Najbliższy mecz na ekranie blokady (stałe powiadomienie)
    var lockScreenOn by remember {
        mutableStateOf(LockScreenPreferences.isEnabled(context) && NextMatchLockScreen.hasPermission(context))
    }
    var lockScreenDenied by remember { mutableStateOf(false) }
    var lockScreenIcon by remember { mutableStateOf(LockScreenPreferences.showStatusIcon(context)) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var widgetTemplate by remember { mutableStateOf(com.nextmatchwidget.app.widget.WidgetTemplate.get(context)) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        lockScreenDenied = !granted
        if (granted) { NextMatchLockScreen.enable(context); lockScreenOn = true; markSaved() }
    }
    val setLockScreen: (Boolean) -> Unit = { on ->
        if (!on) {
            NextMatchLockScreen.disable(context); lockScreenOn = false; markSaved()
        } else if (!NextMatchLockScreen.hasPermission(context) && android.os.Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            NextMatchLockScreen.enable(context); lockScreenOn = true; lockScreenDenied = false; markSaved()
        }
    }

    // Przypomnienie przed meczem
    var reminderMinutes by remember { mutableStateOf(MatchPreferences.reminderMinutes(context)) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var pendingReminder by remember { mutableStateOf<Int?>(null) }
    val applyReminder: (Int) -> Unit = { minutes ->
        reminderMinutes = minutes
        MatchPreferences.setReminderMinutes(context, minutes)
        com.nextmatchwidget.app.reminders.MatchReminders.rescheduleAll(context)
        markSaved()
    }
    val reminderPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pendingReminder?.let { if (granted) applyReminder(it) }
        pendingReminder = null
    }
    val selectReminder: (Int) -> Unit = { minutes ->
        showReminderDialog = false
        if (minutes > 0 && !NextMatchLockScreen.hasPermission(context) && android.os.Build.VERSION.SDK_INT >= 33) {
            pendingReminder = minutes
            reminderPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else applyReminder(minutes)
    }

    // Kopia zapasowa
    var backupMessage by remember { mutableStateOf<Int?>(null) }
    var pendingImport by remember { mutableStateOf<android.net.Uri?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) backupMessage = if (com.nextmatchwidget.app.data.BackupManager.export(context, uri))
            R.string.backup_export_ok else R.string.backup_error
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImport = uri
    }

    // Widgety na ekranie głównym (osobne ustawienia każdego)
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val placedWidgets = remember(savedTick, resumeTick) { loadPlacedWidgets(context) }

    // Własna grafika (widget Premium 4x2)
    val teamId = loadTeamId(context)
    var logoPath by remember {
        mutableStateOf(if (teamId != -1) MatchPreferences.getCustomLogoUri(context, teamId) else null)
    }
    var pendingLogoUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val logoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pendingLogoUri = uri
    }

    pendingLogoUri?.let { uri ->
        MatchlyDialog(
            title = stringResource(R.string.settings_disclaimer_title),
            icon = MatchlyIcons.Info,
            message = stringResource(R.string.settings_disclaimer_msg),
            onDismissRequest = { pendingLogoUri = null },
            dismissText = stringResource(R.string.common_cancel),
            confirmText = stringResource(R.string.settings_disclaimer_accept),
            onConfirm = {
                val savedPath = MatchPreferences.saveCustomLogoFromUri(context, teamId, uri)
                if (savedPath != null) { logoPath = savedPath; markSaved() }
                pendingLogoUri = null
            }
        )
    }

    if (showReminderDialog) {
        MatchlyDialog(
            title = stringResource(R.string.reminder_section),
            icon = MatchlyIcons.Notifications,
            onDismissRequest = { showReminderDialog = false },
            dismissText = stringResource(R.string.common_cancel),
        ) {
            com.nextmatchwidget.app.reminders.MatchReminders.LEAD_OPTIONS.forEach { minutes ->
                MatchlyListItem(
                    title = com.nextmatchwidget.app.reminders.MatchReminders.leadLabel(context, minutes),
                    trailing = {
                        androidx.compose.material3.RadioButton(
                            selected = reminderMinutes == minutes, onClick = null,
                            colors = androidx.compose.material3.RadioButtonDefaults.colors(selectedColor = MatchlyColors.Gold)
                        )
                    },
                    onClick = { selectReminder(minutes) }
                )
            }
        }
    }

    backupMessage?.let { msg ->
        MatchlyDialog(
            title = stringResource(R.string.backup_section),
            icon = if (msg == R.string.backup_error) MatchlyIcons.Error else MatchlyIcons.Check,
            message = stringResource(msg),
            onDismissRequest = { backupMessage = null },
            confirmText = stringResource(R.string.common_ok),
            onConfirm = {
                backupMessage = null
                // Po imporcie: wczytaj dane od nowa
                if (msg == R.string.backup_import_ok) (context as? ComponentActivity)?.recreate()
            }
        )
    }

    pendingImport?.let { uri ->
        MatchlyDialog(
            title = stringResource(R.string.backup_import),
            icon = MatchlyIcons.Download,
            message = stringResource(R.string.backup_import_confirm),
            onDismissRequest = { pendingImport = null },
            dismissText = stringResource(R.string.common_cancel),
            confirmText = stringResource(R.string.backup_import_action),
            destructive = true,
            onConfirm = {
                pendingImport = null
                val ok = com.nextmatchwidget.app.data.BackupManager.import(context, uri)
                if (ok) {
                    com.nextmatchwidget.app.repository.MatchRepository.requestRefresh(context)
                    com.nextmatchwidget.app.reminders.MatchReminders.rescheduleAll(context)
                    if (LockScreenPreferences.isEnabled(context) && NextMatchLockScreen.hasPermission(context)) NextMatchLockScreen.enable(context)
                    scope.launch { try { com.nextmatchwidget.app.widget.WidgetTemplate.updateAllWidgets(context) } catch (e: Exception) { } }
                }
                backupMessage = if (ok) R.string.backup_import_ok else R.string.backup_error
            }
        )
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = MatchlySpacing.screenHorizontal, end = MatchlySpacing.screenHorizontal,
                top = MatchlySpacing.xs, bottom = MatchlySpacing.xxl
            ),
            verticalArrangement = Arrangement.spacedBy(MatchlySpacing.m)
        ) {
            item { MatchlyScreenTitle(stringResource(R.string.settings_title), onBack = onBack) }

            // ── Ekran blokady ────────────────────────────────
            item {
                MatchlySectionTitle(stringResource(R.string.lockscreen_section), icon = MatchlyIcons.Lock)
                MatchlyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(MatchlySpacing.xs)) {
                    MatchlyListItem(
                        title = stringResource(R.string.lockscreen_toggle),
                        subtitle = stringResource(R.string.lockscreen_toggle_sub),
                        icon = MatchlyIcons.Event,
                        trailing = { MatchlySwitch(checked = lockScreenOn, onCheckedChange = setLockScreen) }
                    )
                    if (lockScreenOn) {
                        RowDivider()
                        MatchlyListItem(
                            title = stringResource(R.string.lockscreen_status_icon),
                            subtitle = stringResource(R.string.lockscreen_status_icon_sub),
                            icon = MatchlyIcons.Football,
                            trailing = {
                                MatchlySwitch(checked = lockScreenIcon, onCheckedChange = {
                                    lockScreenIcon = it
                                    LockScreenPreferences.setShowStatusIcon(context, it)
                                    scope.launch { NextMatchLockScreen.update(context) }
                                    markSaved()
                                })
                            }
                        )
                    }
                    if (lockScreenOn || lockScreenDenied) {
                        RowDivider()
                        Column(Modifier.padding(horizontal = MatchlySpacing.s, vertical = MatchlySpacing.xs)) {
                            Text(
                                stringResource(if (lockScreenDenied) R.string.lockscreen_permission_denied else R.string.lockscreen_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (lockScreenDenied) MatchlyColors.Error else MatchlyColors.TextTertiary
                            )
                            Spacer(Modifier.height(MatchlySpacing.xs))
                            Text(
                                stringResource(R.string.lockscreen_notif_settings),
                                style = MaterialTheme.typography.labelLarge,
                                color = MatchlyColors.Gold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(MatchlyRadius.s))
                                    .clickable(role = Role.Button) {
                                        val intent = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        try { context.startActivity(intent) } catch (e: Exception) { }
                                    }
                                    .padding(vertical = MatchlySpacing.xs, horizontal = MatchlySpacing.xxs)
                            )
                        }
                    }
                }
            }

            // ── Przypomnienie przed meczem ───────────────────
            item {
                MatchlySectionTitle(stringResource(R.string.reminder_section), icon = MatchlyIcons.Notifications)
                MatchlyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(MatchlySpacing.xs)) {
                    MatchlyListItem(
                        title = stringResource(R.string.reminder_toggle),
                        subtitle = stringResource(R.string.reminder_toggle_sub),
                        icon = MatchlyIcons.Notifications,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(com.nextmatchwidget.app.reminders.MatchReminders.leadLabel(context, reminderMinutes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (reminderMinutes > 0) MatchlyColors.Gold else MatchlyColors.TextSecondary)
                                MatchlyIcon(MatchlyIcons.ChevronRight, contentDescription = null)
                            }
                        },
                        onClick = { showReminderDialog = true }
                    )
                    if (reminderMinutes > 0 && !NextMatchLockScreen.hasPermission(context)) {
                        RowDivider()
                        Text(stringResource(R.string.lockscreen_permission_denied), style = MaterialTheme.typography.bodySmall,
                            color = MatchlyColors.Error,
                            modifier = Modifier.padding(horizontal = MatchlySpacing.s, vertical = MatchlySpacing.xs))
                    }
                }
            }

            // ── Widgety na ekranie (osobna drużyna i wygląd) ─
            item {
                MatchlySectionTitle(stringResource(R.string.widgets_placed_section), icon = MatchlyIcons.Widgets)
                MatchlyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(MatchlySpacing.xs)) {
                    if (placedWidgets.isEmpty()) {
                        Text(stringResource(R.string.widgets_placed_empty), style = MaterialTheme.typography.bodySmall,
                            color = MatchlyColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = MatchlySpacing.s, vertical = MatchlySpacing.s))
                    } else {
                        placedWidgets.forEachIndexed { i, w ->
                            if (i > 0) RowDivider()
                            MatchlyListItem(
                                title = stringResource(R.string.widgets_placed_item, w.sizeLabel, i + 1),
                                subtitle = w.subtitle,
                                icon = MatchlyIcons.Widgets,
                                trailing = { MatchlyIcon(MatchlyIcons.ChevronRight, contentDescription = null) },
                                onClick = {
                                    context.startActivity(
                                        com.nextmatchwidget.app.widget.WidgetConfigActivity.intent(context, w.appWidgetId)
                                    )
                                }
                            )
                        }
                    }
                }
                Text(stringResource(R.string.widgets_placed_hint), style = MaterialTheme.typography.bodySmall,
                    color = MatchlyColors.TextTertiary, modifier = Modifier.padding(top = MatchlySpacing.xs))
            }

            // ── Wygląd widgetu ───────────────────────────────
            item {
                MatchlySectionTitle(stringResource(R.string.settings_section_widget), icon = MatchlyIcons.Widgets)
                Text(stringResource(R.string.settings_widget_template), style = MaterialTheme.typography.labelMedium,
                    color = MatchlyColors.TextSecondary, modifier = Modifier.padding(bottom = MatchlySpacing.xs))
                MatchlySegmentedControl(
                    options = listOf(
                        MatchlyIcons.Widgets to stringResource(R.string.settings_widget_template_classic),
                        MatchlyIcons.Premium to stringResource(R.string.settings_widget_template_v2)
                    ),
                    selectedIndex = if (widgetTemplate == com.nextmatchwidget.app.widget.WidgetTemplate.V2) 1 else 0,
                    onSelect = { index ->
                        val t = if (index == 1) com.nextmatchwidget.app.widget.WidgetTemplate.V2 else com.nextmatchwidget.app.widget.WidgetTemplate.CLASSIC
                        if (t != widgetTemplate) {
                            widgetTemplate = t
                            com.nextmatchwidget.app.widget.WidgetTemplate.set(context, t)
                            scope.launch { com.nextmatchwidget.app.widget.WidgetTemplate.updateAllWidgets(context) }
                            markSaved()
                        }
                    }
                )
                Spacer(Modifier.height(MatchlySpacing.m))
                MatchlyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(MatchlySpacing.xs)) {
                    SwitchRow(MatchlyIcons.Football, R.string.settings_logo, R.string.settings_logo_sub, showLogo) {
                        showLogo = it; MatchPreferences.setShowLogo(context, it); markSaved()
                    }
                    RowDivider()
                    SwitchRow(MatchlyIcons.Schedule, R.string.settings_24h, R.string.settings_24h_sub, use24h) {
                        use24h = it; MatchPreferences.setUse24h(context, it); markSaved()
                    }
                    RowDivider()
                    SwitchRow(MatchlyIcons.Tv, R.string.settings_tv, R.string.settings_tv_sub, showTv,
                        premiumOnly = true, isPremium = isPremium) {
                        showTv = it; MatchPreferences.setShowTvChannel(context, it); markSaved()
                    }
                    RowDivider()
                    SwitchRow(MatchlyIcons.Stadium, R.string.settings_venue, R.string.settings_venue_sub, showVenue,
                        premiumOnly = true, isPremium = isPremium) {
                        showVenue = it; MatchPreferences.setShowVenue(context, it); markSaved()
                    }
                }
            }

            // ── Kolor tła (Premium) ──────────────────────────
            item {
                MatchlySectionTitle(
                    stringResource(R.string.settings_bg_color), icon = MatchlyIcons.Palette,
                    action = { MatchlyPremiumBadge(stringResource(R.string.badge_premium)) }
                )
                MatchlyCard(Modifier.fillMaxWidth().alpha(if (isPremium) 1f else 0.6f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(MatchlySpacing.xs)) {
                        WIDGET_BG_COLORS.forEach { (colorInt, nameRes) ->
                            val selected = selectedColor == colorInt
                            val name = stringResource(nameRes)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(MatchlyRadius.s))
                                    .background(Color(colorInt.toLong() and 0xFFFFFFFFL))
                                    .border(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) MatchlyColors.Gold else MatchlyColors.Border,
                                        RoundedCornerShape(MatchlyRadius.s)
                                    )
                                    .semantics { contentDescription = name; this.selected = selected }
                                    .clickable(enabled = isPremium, role = Role.RadioButton) {
                                        selectedColor = colorInt
                                        MatchPreferences.setWidgetBgColor(context, colorInt)
                                        markSaved()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) MatchlyIcon(MatchlyIcons.Check, contentDescription = null,
                                    tint = MatchlyColors.Gold, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(MatchlySpacing.s))
                    Text(
                        if (isPremium) stringResource(R.string.settings_refresh_note) else stringResource(R.string.settings_locked_premium),
                        style = MaterialTheme.typography.bodySmall, color = MatchlyColors.TextTertiary
                    )
                }
            }

            // ── Przezroczystość ──────────────────────────────
            item {
                MatchlyCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MatchlyIconBadge(MatchlyIcons.Palette)
                        Spacer(Modifier.width(MatchlySpacing.s))
                        Text(stringResource(R.string.settings_transparency), style = MaterialTheme.typography.titleSmall,
                            color = MatchlyColors.TextPrimary, modifier = Modifier.weight(1f))
                        Text("${(bgAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = MatchlyColors.Gold)
                    }
                    Slider(
                        value = bgAlpha,
                        onValueChange = { bgAlpha = it; MatchPreferences.setBgTransparency(context, it) },
                        valueRange = 0.3f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = MatchlyColors.Gold,
                            activeTrackColor = MatchlyColors.Gold,
                            inactiveTrackColor = MatchlyColors.SurfaceHigh
                        )
                    )
                }
            }

            // ── Ikona wyjazdu ────────────────────────────────
            item {
                MatchlySectionTitle(stringResource(R.string.settings_away_icon), icon = MatchlyIcons.Plane)
                MatchlyCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_away_icon_sub), style = MaterialTheme.typography.bodySmall,
                        color = MatchlyColors.TextSecondary)
                    Spacer(Modifier.height(MatchlySpacing.s))
                    Row(horizontalArrangement = Arrangement.spacedBy(MatchlySpacing.xs)) {
                        listOf(
                            Triple(AwayIcon.PLANE, MatchlyIcons.Plane, R.string.settings_away_plane),
                            Triple(AwayIcon.BUS, MatchlyIcons.Bus, R.string.settings_away_bus),
                            Triple(AwayIcon.CAR, MatchlyIcons.Car, R.string.settings_away_car),
                        ).forEach { (icon, iconRes, labelRes) ->
                            val locked = icon != AwayIcon.PLANE && !isPremium
                            AwayOption(
                                icon = iconRes,
                                label = stringResource(labelRes),
                                selected = awayIconPref == icon && !locked,
                                locked = locked,
                                modifier = Modifier.weight(1f)
                            ) {
                                awayIconPref = icon
                                MatchPreferences.setAwayIcon(context, icon)
                                markSaved()
                            }
                        }
                    }
                }
            }

            // ── Własna grafika ───────────────────────────────
            item {
                MatchlySectionTitle(
                    stringResource(R.string.settings_custom_logo), icon = MatchlyIcons.Football,
                    action = { MatchlyPremiumBadge(stringResource(R.string.badge_premium)) }
                )
                MatchlyCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_custom_logo_sub), style = MaterialTheme.typography.bodySmall,
                        color = MatchlyColors.TextSecondary)
                    Spacer(Modifier.height(MatchlySpacing.s))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(MatchlyRadius.m))
                                .background(MatchlyColors.SurfaceHigh)
                                .border(1.dp, MatchlyColors.Border, RoundedCornerShape(MatchlyRadius.m)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (logoPath != null) {
                                Image(
                                    painter = rememberAsyncImagePainter(logoPath),
                                    contentDescription = stringResource(R.string.settings_custom_logo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                MatchlyIcon(MatchlyIcons.Football, contentDescription = null, tint = MatchlyColors.TextTertiary)
                            }
                        }
                        Spacer(Modifier.width(MatchlySpacing.s))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MatchlySpacing.xs)) {
                            MatchlySecondaryButton(
                                text = stringResource(if (logoPath != null) R.string.settings_custom_logo_change else R.string.settings_custom_logo_upload),
                                onClick = { logoLauncher.launch("image/*") },
                                icon = MatchlyIcons.Add,
                                enabled = teamId != -1,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (logoPath != null) {
                                Text(
                                    stringResource(R.string.settings_custom_logo_remove),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MatchlyColors.Error,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(MatchlyRadius.s))
                                        .clickable(role = Role.Button) {
                                            MatchPreferences.clearCustomLogo(context, teamId)
                                            logoPath = null
                                            markSaved()
                                        }
                                        .padding(vertical = MatchlySpacing.xs, horizontal = MatchlySpacing.xxs)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(MatchlySpacing.s))
                    Text(
                        stringResource(
                            when {
                                teamId == -1 -> R.string.settings_custom_logo_no_team
                                logoPath != null -> R.string.settings_custom_logo_ok
                                else -> R.string.settings_custom_logo_rights
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (logoPath != null) MatchlyColors.Gold else MatchlyColors.TextTertiary
                    )
                }
            }

            // ── Kopia zapasowa ───────────────────────────────
            item {
                MatchlySectionTitle(stringResource(R.string.backup_section), icon = MatchlyIcons.Upload)
                MatchlyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(MatchlySpacing.xs)) {
                    MatchlyListItem(
                        title = stringResource(R.string.backup_export),
                        subtitle = stringResource(R.string.backup_export_sub),
                        icon = MatchlyIcons.Upload,
                        trailing = { MatchlyIcon(MatchlyIcons.ChevronRight, contentDescription = null) },
                        onClick = { exportLauncher.launch(com.nextmatchwidget.app.data.BackupManager.fileName()) }
                    )
                    RowDivider()
                    MatchlyListItem(
                        title = stringResource(R.string.backup_import),
                        subtitle = stringResource(R.string.backup_import_sub),
                        icon = MatchlyIcons.Download,
                        trailing = { MatchlyIcon(MatchlyIcons.ChevronRight, contentDescription = null) },
                        onClick = { importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }
                    )
                }
            }

            // ── Język ────────────────────────────────────────
            item {
                MatchlySectionTitle(stringResource(R.string.settings_language), icon = MatchlyIcons.Language)
                MatchlySegmentedControl(
                    options = listOf(MatchlyIcons.Language to "Polski", MatchlyIcons.Language to "English"),
                    selectedIndex = if (language == "en") 1 else 0,
                    onSelect = { index ->
                        val code = if (index == 1) "en" else "pl"
                        if (code != language) {
                            language = code
                            MatchPreferences.setAppLanguage(context, code)
                            (context as? ComponentActivity)?.recreate()
                        }
                    }
                )
            }

            item {
                Text(stringResource(R.string.settings_refresh_note), style = MaterialTheme.typography.bodySmall,
                    color = MatchlyColors.TextTertiary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }

        // Potwierdzenie zapisu
        SavedToast(savedTick, Modifier.align(Alignment.BottomCenter).padding(bottom = MatchlySpacing.l))
    }
}

// ── Widgety na ekranie ────────────────────────────────────────

private data class PlacedWidget(val appWidgetId: Int, val sizeLabel: String, val subtitle: String)

private fun loadPlacedWidgets(context: android.content.Context): List<PlacedWidget> {
    val manager = android.appwidget.AppWidgetManager.getInstance(context)
    val providers = listOf(
        com.nextmatchwidget.app.widget.MatchWidgetReceiver::class.java to "4×1",
        com.nextmatchwidget.app.widget.MatchWidgetSmallReceiver::class.java to "2×1",
        com.nextmatchwidget.app.widget.MatchWidgetLargeReceiver::class.java to "4×2",
    )
    val custom = com.nextmatchwidget.app.data.loadCustomTeams(context)
    return providers.flatMap { (cls, label) ->
        val ids = try { manager.getAppWidgetIds(android.content.ComponentName(context, cls)) } catch (e: Exception) { IntArray(0) }
        ids.map { id ->
            val cfg = com.nextmatchwidget.app.data.WidgetConfigStore.load(context, id)
            val (tid, _) = com.nextmatchwidget.app.data.WidgetConfigStore.resolveTeam(context, cfg)
            val name = (custom + com.nextmatchwidget.app.data.ALL_TEAMS).firstOrNull { it.id == tid }?.name ?: "—"
            val own = cfg.template != null || cfg.bgColor != null || cfg.transparency != null
            val extra = context.getString(if (own) R.string.widgets_placed_own else R.string.widgets_placed_default)
            PlacedWidget(id, label, "$name · $extra")
        }
    }
}

// ── Elementy ekranu ───────────────────────────────────────────

@Composable
private fun SwitchRow(
    @DrawableRes icon: Int,
    titleRes: Int,
    subtitleRes: Int,
    checked: Boolean,
    premiumOnly: Boolean = false,
    isPremium: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    val locked = premiumOnly && !isPremium
    MatchlyListItem(
        title = stringResource(titleRes),
        subtitle = if (locked) stringResource(R.string.settings_locked_premium) else stringResource(subtitleRes),
        icon = icon,
        modifier = Modifier.alpha(if (locked) 0.6f else 1f),
        trailing = {
            MatchlySwitch(
                checked = checked && !locked,
                onCheckedChange = { if (!locked) onChange(it) },
                enabled = !locked
            )
        }
    )
}

@Composable
private fun RowDivider() {
    HorizontalDivider(color = MatchlyColors.Border, modifier = Modifier.padding(start = 64.dp))
}

@Composable
private fun AwayOption(
    @DrawableRes icon: Int,
    label: String,
    selected: Boolean,
    locked: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(MatchlyRadius.m))
            .background(if (selected) MatchlyColors.Gold else MatchlyColors.SurfaceHigh)
            .border(1.dp, if (selected) MatchlyColors.Gold else MatchlyColors.Border, RoundedCornerShape(MatchlyRadius.m))
            .clickable(enabled = !locked, role = Role.RadioButton, onClick = onClick)
            .alpha(if (locked) 0.5f else 1f)
            .padding(vertical = MatchlySpacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(painterResource(icon), contentDescription = null,
            tint = if (selected) MatchlyColors.OnGold else MatchlyColors.TextSecondary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(MatchlySpacing.xxs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelMedium,
                color = if (selected) MatchlyColors.OnGold else MatchlyColors.TextSecondary)
            if (locked) {
                Spacer(Modifier.width(MatchlySpacing.xxs))
                Icon(painterResource(MatchlyIcons.Lock), contentDescription = null,
                    tint = MatchlyColors.TextTertiary, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun SavedToast(tick: Int, modifier: Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(tick) {
        if (tick > 0) {
            visible = true
            kotlinx.coroutines.delay(1800)
            visible = false
        }
    }
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MatchlyColors.SurfaceHigh)
                .border(1.dp, MatchlyColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(50))
                .padding(horizontal = MatchlySpacing.m, vertical = MatchlySpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MatchlyIcon(MatchlyIcons.Check, contentDescription = null, tint = MatchlyColors.Gold, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(MatchlySpacing.xxs))
            Text(stringResource(R.string.settings_saved), style = MaterialTheme.typography.labelLarge, color = MatchlyColors.TextPrimary)
        }
    }
}
