package com.nextmatchwidget.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.ui.components.*
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyIcons
import com.nextmatchwidget.app.ui.theme.MatchlySpacing
import kotlinx.coroutines.launch

/**
 * Onboarding Matchly 2.0 — pokazywany raz (nowym użytkownikom i raz po aktualizacji).
 * Strona 1: logo i korzyści. Strona 2: jak dodać widget.
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val lastPage = pagerState.currentPage == 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatchlyColors.Background)
            .systemBarsPadding()
            .padding(horizontal = MatchlySpacing.screenHorizontal, vertical = MatchlySpacing.m)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!lastPage) {
                TextButton(onClick = onFinish) {
                    Text(stringResource(R.string.onb_skip), color = MatchlyColors.TextSecondary,
                        style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Spacer(Modifier.height(48.dp))
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (page == 0) IntroPage() else WidgetPage()
            }
        }

        // Kropki stron
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = MatchlySpacing.m),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(2) { index ->
                val active = pagerState.currentPage == index
                val width by animateDpAsState(if (active) 22.dp else 8.dp, label = "dot")
                val color by animateColorAsState(if (active) MatchlyColors.Gold else MatchlyColors.BorderStrong, label = "dotColor")
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }

        MatchlyPrimaryButton(
            text = stringResource(if (lastPage) R.string.onb_start else R.string.onb_next),
            onClick = {
                if (lastPage) onFinish()
                else scope.launch { pagerState.animateScrollToPage(1) }
            },
            icon = if (lastPage) MatchlyIcons.Check else MatchlyIcons.ChevronRight,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun IntroPage() {
    Image(painterResource(R.drawable.matchly_logo_app), contentDescription = "Matchly logo", modifier = Modifier.size(168.dp))
    Spacer(Modifier.height(MatchlySpacing.m))
    Text("Matchly", style = MaterialTheme.typography.displaySmall, color = MatchlyColors.TextPrimary)
    Text(stringResource(R.string.onb_tagline), style = MaterialTheme.typography.bodyLarge,
        color = MatchlyColors.TextSecondary, textAlign = TextAlign.Center)
    Spacer(Modifier.height(MatchlySpacing.xl))
    Column(verticalArrangement = Arrangement.spacedBy(MatchlySpacing.xs), modifier = Modifier.fillMaxWidth()) {
        listOf(
            Triple(MatchlyIcons.Teams, R.string.onb_f1, R.string.onb_f1_sub),
            Triple(MatchlyIcons.Calendar, R.string.onb_f2, R.string.onb_f2_sub),
            Triple(MatchlyIcons.Widgets, R.string.onb_f3, R.string.onb_f3_sub),
            Triple(MatchlyIcons.Settings, R.string.onb_f4, R.string.onb_f4_sub),
        ).forEach { (icon, title, sub) ->
            MatchlyListItem(title = stringResource(title), subtitle = stringResource(sub), icon = icon)
        }
    }
}

@Composable
private fun WidgetPage() {
    MatchlyIcon(MatchlyIcons.Widgets, contentDescription = null, tint = MatchlyColors.Gold, modifier = Modifier.size(56.dp))
    Spacer(Modifier.height(MatchlySpacing.m))
    Text(stringResource(R.string.onb_widget_title), style = MaterialTheme.typography.headlineSmall,
        color = MatchlyColors.TextPrimary, textAlign = TextAlign.Center)
    Text(stringResource(R.string.onb_widget_sub), style = MaterialTheme.typography.bodyMedium,
        color = MatchlyColors.TextSecondary, textAlign = TextAlign.Center)
    Spacer(Modifier.height(MatchlySpacing.xl))
    MatchlyCard(Modifier.fillMaxWidth()) {
        listOf(
            MatchlyIcons.Home to R.string.widget_howto_step1,
            MatchlyIcons.Widgets to R.string.widget_howto_step2,
            MatchlyIcons.Search to R.string.widget_howto_step3,
            MatchlyIcons.Check to R.string.widget_howto_step4,
        ).forEachIndexed { i, (icon, text) ->
            Row(Modifier.padding(vertical = MatchlySpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                MatchlyIconBadge(icon)
                Spacer(Modifier.width(MatchlySpacing.s))
                Text("${i + 1}. ${stringResource(text)}", style = MaterialTheme.typography.bodyMedium,
                    color = MatchlyColors.TextPrimary)
            }
        }
    }
}
