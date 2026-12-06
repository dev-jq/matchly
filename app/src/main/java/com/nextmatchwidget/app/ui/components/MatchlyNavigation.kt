package com.nextmatchwidget.app.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyIcons
import com.nextmatchwidget.app.ui.theme.MatchlyRadius
import com.nextmatchwidget.app.ui.theme.MatchlySpacing

/** Zakładki dolnej nawigacji. */
enum class MatchlyTab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    START(R.string.nav_start, MatchlyIcons.Home),
    TEAMS(R.string.nav_teams, MatchlyIcons.Teams),
    MATCHES(R.string.nav_matches, MatchlyIcons.Calendar),
    MORE(R.string.nav_more, MatchlyIcons.More),
}

@Composable
fun MatchlyBottomBar(selected: MatchlyTab, onSelect: (MatchlyTab) -> Unit) {
    Column {
        HorizontalDivider(color = MatchlyColors.Border, thickness = 1.dp)
        NavigationBar(containerColor = MatchlyColors.BackgroundRaised, tonalElevation = 0.dp) {
            MatchlyTab.entries.forEach { tab ->
                val label = stringResource(tab.label)
                NavigationBarItem(
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
                    icon = { Icon(painterResource(tab.icon), contentDescription = null, modifier = Modifier.size(24.dp)) },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MatchlyColors.Gold,
                        selectedTextColor = MatchlyColors.Gold,
                        indicatorColor = MatchlyColors.GoldSoft,
                        unselectedIconColor = MatchlyColors.TextSecondary,
                        unselectedTextColor = MatchlyColors.TextSecondary,
                    )
                )
            }
        }
    }
}

/**
 * Nagłówek marki: logo, nazwa, podtytuł i oznaczenie planu (Premium / Free) w prawym górnym rogu.
 */
@Composable
fun MatchlyBrandHeader(modifier: Modifier = Modifier) {
    val isPremium = MatchPreferences.isPremium(LocalContext.current)
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.matchly_logo_app),
            contentDescription = "Matchly logo",
            modifier = Modifier.size(44.dp)
        )
        Spacer(Modifier.width(MatchlySpacing.s))
        Column(Modifier.weight(1f)) {
            Text("Matchly", style = MaterialTheme.typography.headlineSmall, color = MatchlyColors.TextPrimary)
            Text(stringResource(R.string.header_subtitle), style = MaterialTheme.typography.bodySmall,
                color = MatchlyColors.TextSecondary, maxLines = 1)
        }
        Spacer(Modifier.width(MatchlySpacing.xs))
        Box(Modifier.align(Alignment.Top).padding(top = 2.dp)) {
            if (isPremium) {
                MatchlyPremiumBadge(stringResource(R.string.badge_premium))
            } else {
                Text(
                    stringResource(R.string.badge_free),
                    style = MaterialTheme.typography.labelSmall,
                    color = MatchlyColors.TextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(MatchlyRadius.s))
                        .border(1.dp, MatchlyColors.Border, RoundedCornerShape(MatchlyRadius.s))
                        .background(MatchlyColors.Surface)
                        .padding(horizontal = MatchlySpacing.xs, vertical = 3.dp)
                )
            }
        }
    }
}

/** Nagłówek podstrony: przycisk wstecz + tytuł. */
@Composable
fun MatchlyScreenTitle(title: String, onBack: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                MatchlyIcon(MatchlyIcons.Back, contentDescription = stringResource(R.string.common_back),
                    tint = MatchlyColors.TextPrimary)
            }
            Spacer(Modifier.width(MatchlySpacing.xxs))
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MatchlyColors.TextPrimary)
    }
}
