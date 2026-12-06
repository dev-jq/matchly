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

// Polityka prywatności (Matchly 2.0). Treść jak w 1.0 (poprawione polskie znaki), dodana wersja EN.

@Composable
@Suppress("UNUSED_PARAMETER")
fun PrivacyScreen(onMenuToggle: () -> Unit = {}, onBack: (() -> Unit)? = null) {
    val sections = listOf(
        R.string.privacy_s1_title to R.string.privacy_s1,
        R.string.privacy_s2_title to R.string.privacy_s2,
        R.string.privacy_s3_title to R.string.privacy_s3,
        R.string.privacy_s4_title to R.string.privacy_s4,
        R.string.privacy_s5_title to R.string.privacy_s5,
        R.string.privacy_s6_title to R.string.privacy_s6,
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MatchlySpacing.screenHorizontal, vertical = MatchlySpacing.xs),
        verticalArrangement = Arrangement.spacedBy(MatchlySpacing.m)
    ) {
        MatchlyScreenTitle(stringResource(R.string.privacy_title), onBack = onBack)
        Text(stringResource(R.string.privacy_updated), style = MaterialTheme.typography.bodySmall, color = MatchlyColors.TextTertiary)
        MatchlyCard(Modifier.fillMaxWidth()) {
            sections.forEachIndexed { index, (title, body) ->
                Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = MatchlyColors.TextPrimary)
                Spacer(Modifier.height(MatchlySpacing.xxs))
                Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = MatchlyColors.TextSecondary)
                if (index != sections.lastIndex) {
                    Spacer(Modifier.height(MatchlySpacing.m))
                    HorizontalDivider(color = MatchlyColors.Border)
                    Spacer(Modifier.height(MatchlySpacing.m))
                }
            }
        }
        Spacer(Modifier.height(MatchlySpacing.l))
    }
}
