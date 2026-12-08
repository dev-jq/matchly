package com.nextmatchwidget.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.nextmatchwidget.app.BuildConfig
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.ui.components.*
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyIcons
import com.nextmatchwidget.app.ui.theme.MatchlySpacing

// Zakładka „Więcej”: ustawienia, Premium, informacje o aplikacji.

@Composable
fun MoreScreen(
    onOpenSettings: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSupport: () -> Unit = {},
) {
    val isPremium = MatchPreferences.isPremium(LocalContext.current)
    val chevron: @Composable () -> Unit = {
        MatchlyIcon(MatchlyIcons.ChevronRight, contentDescription = null)
    }
    val activeBadge: @Composable () -> Unit = {
        MatchlyPremiumBadge(stringResource(R.string.more_premium_active))
    }
    val divider: @Composable () -> Unit = { HorizontalDivider(color = MatchlyColors.Border) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MatchlySpacing.screenHorizontal, vertical = MatchlySpacing.l),
        verticalArrangement = Arrangement.spacedBy(MatchlySpacing.m)
    ) {
        MatchlyBrandHeader()
        MatchlyScreenTitle(stringResource(R.string.more_title))

        MatchlyCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(MatchlySpacing.xs)) {
            MatchlyListItem(
                title = stringResource(R.string.more_settings),
                subtitle = stringResource(R.string.more_settings_sub),
                icon = MatchlyIcons.Settings,
                trailing = chevron,
                onClick = onOpenSettings
            )
            divider()
            MatchlyListItem(
                title = stringResource(R.string.more_premium),
                subtitle = stringResource(R.string.more_premium_sub),
                icon = MatchlyIcons.Premium,
                trailing = if (isPremium) activeBadge else chevron,
                onClick = onOpenPremium
            )
        }

        MatchlyCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(MatchlySpacing.xs)) {
            MatchlyListItem(
                title = stringResource(R.string.more_privacy),
                icon = MatchlyIcons.Lock,
                trailing = chevron,
                onClick = onOpenPrivacy
            )
            divider()
            MatchlyListItem(
                title = stringResource(R.string.support_title),
                subtitle = stringResource(R.string.support_subtitle),
                icon = MatchlyIcons.Coffee,
                trailing = chevron,
                onClick = onOpenSupport
            )
            divider()
            MatchlyListItem(
                title = stringResource(R.string.more_about),
                subtitle = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                icon = MatchlyIcons.Info,
                trailing = chevron,
                onClick = onOpenAbout
            )
        }
    }
}

/** Zakładka „Mecze”, gdy użytkownik nie ma jeszcze własnej drużyny. */
@Composable
fun MatchesEmptyScreen(onAddCustomTeam: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = MatchlySpacing.screenHorizontal, vertical = MatchlySpacing.l),
        verticalArrangement = Arrangement.spacedBy(MatchlySpacing.xl)
    ) {
        MatchlyBrandHeader()
        MatchlyCard(modifier = Modifier.fillMaxWidth()) {
            MatchlyEmptyState(
                icon = MatchlyIcons.Calendar,
                title = stringResource(R.string.matches_empty_title),
                message = stringResource(R.string.matches_empty_msg),
                actionText = stringResource(R.string.home_action_add_team),
                onAction = onAddCustomTeam
            )
        }
    }
}
