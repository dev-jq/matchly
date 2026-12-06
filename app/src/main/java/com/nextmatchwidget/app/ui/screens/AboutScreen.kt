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

// Informacje o aplikacji (Matchly 2.0).

@Composable
@Suppress("UNUSED_PARAMETER")
fun AboutScreen(onMenuToggle: () -> Unit = {}, onBack: (() -> Unit)? = null) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MatchlySpacing.screenHorizontal, vertical = MatchlySpacing.xs),
        verticalArrangement = Arrangement.spacedBy(MatchlySpacing.m)
    ) {
        MatchlyScreenTitle(stringResource(R.string.more_about), onBack = onBack)
        MatchlyCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(MatchlySpacing.xl)) {
            Image(painterResource(R.drawable.matchly_logo_app), contentDescription = "Matchly logo",
                modifier = Modifier.size(120.dp).align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(MatchlySpacing.s))
            Text("Matchly", style = MaterialTheme.typography.headlineMedium, color = MatchlyColors.TextPrimary,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.labelMedium,
                color = MatchlyColors.Gold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(MatchlySpacing.m))
            HorizontalDivider(color = MatchlyColors.Border)
            Spacer(Modifier.height(MatchlySpacing.m))
            Text(stringResource(R.string.about_tagline), style = MaterialTheme.typography.bodyMedium,
                color = MatchlyColors.TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(MatchlySpacing.xs))
            Text(stringResource(R.string.about_rights), style = MaterialTheme.typography.bodySmall,
                color = MatchlyColors.TextTertiary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        MatchlyCard(Modifier.fillMaxWidth()) {
            MatchlySectionTitle(stringResource(R.string.about_licenses_title), icon = MatchlyIcons.Info)
            Text(stringResource(R.string.about_licenses), style = MaterialTheme.typography.bodySmall,
                color = MatchlyColors.TextSecondary)
        }
    }
}
