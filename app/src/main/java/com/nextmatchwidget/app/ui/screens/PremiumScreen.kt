package com.nextmatchwidget.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nextmatchwidget.app.BuildConfig
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.ui.components.*
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyIcons
import com.nextmatchwidget.app.ui.theme.MatchlySpacing

// Ekran Premium (Matchly 2.0). Zakup pozostaje wyłączony, jak w 1.0 (onPurchase nie jest podłączony).

@Composable
@Suppress("UNUSED_PARAMETER")
fun PremiumScreen(onMenuToggle: () -> Unit = {}, onPurchase: () -> Unit = {}, onBack: (() -> Unit)? = null) {
    val isPremium = MatchPreferences.isPremium(LocalContext.current)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MatchlySpacing.screenHorizontal, vertical = MatchlySpacing.xs),
        verticalArrangement = Arrangement.spacedBy(MatchlySpacing.m)
    ) {
        MatchlyScreenTitle(stringResource(R.string.more_premium), onBack = onBack)
        MatchlyCard(Modifier.fillMaxWidth(), highlighted = true, contentPadding = androidx.compose.foundation.layout.PaddingValues(MatchlySpacing.xl)) {
            MatchlyIcon(MatchlyIcons.Premium, contentDescription = null, tint = MatchlyColors.Gold,
                modifier = Modifier.size(48.dp).align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(MatchlySpacing.s))
            Text(stringResource(R.string.premium_title), style = MaterialTheme.typography.headlineSmall,
                color = MatchlyColors.TextPrimary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.premium_subtitle), style = MaterialTheme.typography.bodyMedium,
                color = MatchlyColors.TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(MatchlySpacing.l))
            listOf(
                MatchlyIcons.Calendar to R.string.premium_f1,
                MatchlyIcons.Football to R.string.premium_f2,
                MatchlyIcons.Tv to R.string.premium_f3,
                MatchlyIcons.Check to R.string.premium_f4,
            ).forEach { (icon, text) ->
                Row(Modifier.fillMaxWidth().padding(vertical = MatchlySpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    MatchlyIconBadge(icon)
                    Spacer(Modifier.width(MatchlySpacing.s))
                    Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = MatchlyColors.TextPrimary)
                }
            }
            Spacer(Modifier.height(MatchlySpacing.l))
            if (isPremium) {
                Text(stringResource(R.string.premium_active_msg), style = MaterialTheme.typography.titleSmall,
                    color = MatchlyColors.Gold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            } else {
                MatchlyPrimaryButton(stringResource(R.string.premium_buy), onClick = { /* zakup wyłączony jak w 1.0 */ },
                    icon = MatchlyIcons.Premium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(MatchlySpacing.xs))
                Text(stringResource(R.string.premium_price), style = MaterialTheme.typography.bodySmall,
                    color = MatchlyColors.TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
