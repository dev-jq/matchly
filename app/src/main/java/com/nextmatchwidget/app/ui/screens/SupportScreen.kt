package com.nextmatchwidget.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.ui.components.*
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyIcons
import com.nextmatchwidget.app.ui.theme.MatchlySpacing

private const val SUPPORT_URL = "https://buycoffee.to/dev-jq"

/** Dobrowolne wsparcie autora — otwiera buycoffee.to w przeglądarce, aplikacja nie przekazuje żadnych danych. */
@Composable
fun SupportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MatchlySpacing.screenHorizontal, vertical = MatchlySpacing.xs),
        verticalArrangement = Arrangement.spacedBy(MatchlySpacing.m)
    ) {
        MatchlyScreenTitle(stringResource(R.string.support_title), onBack = onBack)
        MatchlyCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(MatchlySpacing.l)) {
            MatchlyIconBadge(MatchlyIcons.Coffee)
            Spacer(Modifier.height(MatchlySpacing.s))
            Text(stringResource(R.string.support_card_title), style = MaterialTheme.typography.titleLarge,
                color = MatchlyColors.TextPrimary)
            Spacer(Modifier.height(MatchlySpacing.xs))
            Text(stringResource(R.string.support_card_text), style = MaterialTheme.typography.bodyMedium,
                color = MatchlyColors.TextSecondary)
            Spacer(Modifier.height(MatchlySpacing.l))
            MatchlyPrimaryButton(
                text = stringResource(R.string.support_button),
                onClick = {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SUPPORT_URL))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: Exception) { }
                },
                icon = MatchlyIcons.Coffee,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(MatchlySpacing.s))
            Text(stringResource(R.string.support_methods), style = MaterialTheme.typography.bodySmall,
                color = MatchlyColors.TextSecondary)
            Spacer(Modifier.height(MatchlySpacing.xxs))
            Text(stringResource(R.string.support_privacy_note), style = MaterialTheme.typography.bodySmall,
                color = MatchlyColors.TextTertiary)
        }
    }
}
