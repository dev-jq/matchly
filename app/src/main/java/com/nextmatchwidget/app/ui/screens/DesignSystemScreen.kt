package com.nextmatchwidget.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.ui.components.*
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyIcons
import com.nextmatchwidget.app.ui.theme.MatchlyRadius
import com.nextmatchwidget.app.ui.theme.MatchlySpacing

/**
 * Podgląd Design Systemu — dostępny tylko w buildach debug (menu → „Design System”).
 * Służy do akceptacji tokenów i komponentów na prawdziwym urządzeniu.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignSystemScreen(onBack: () -> Unit) {
    var switchA by remember { mutableStateOf(true) }
    var switchB by remember { mutableStateOf(false) }
    var field by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatchlyColors.Background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MatchlySpacing.screenHorizontal, vertical = MatchlySpacing.m),
        verticalArrangement = Arrangement.spacedBy(MatchlySpacing.m)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                MatchlyIcon(MatchlyIcons.Back, contentDescription = "Wstecz", tint = MatchlyColors.TextPrimary)
            }
            Text("Design System", style = MaterialTheme.typography.headlineSmall, color = MatchlyColors.TextPrimary)
        }

        // Logo
        MatchlyCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.matchly_logo_app), contentDescription = null, modifier = Modifier.size(72.dp))
                Spacer(Modifier.width(MatchlySpacing.m))
                Column {
                    Text("Matchly", style = MaterialTheme.typography.displaySmall, color = MatchlyColors.TextPrimary)
                    Text("Następny mecz w zasięgu wzroku", style = MaterialTheme.typography.bodyMedium, color = MatchlyColors.TextSecondary)
                }
            }
        }

        // Kolory
        MatchlySectionTitle("Kolory", icon = MatchlyIcons.Palette)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MatchlySpacing.xs), verticalArrangement = Arrangement.spacedBy(MatchlySpacing.xs)) {
            Swatch("Background", MatchlyColors.Background)
            Swatch("Surface", MatchlyColors.Surface)
            Swatch("SurfaceHigh", MatchlyColors.SurfaceHigh)
            Swatch("Border", MatchlyColors.Border)
            Swatch("Gold", MatchlyColors.Gold)
            Swatch("TextPrimary", MatchlyColors.TextPrimary)
            Swatch("TextSecondary", MatchlyColors.TextSecondary)
            Swatch("Live", MatchlyColors.Live)
            Swatch("Error", MatchlyColors.Error)
        }

        // Typografia
        MatchlySectionTitle("Typografia — Manrope")
        MatchlyCard(modifier = Modifier.fillMaxWidth()) {
            val t = MaterialTheme.typography
            Text("Display 32 · FC Barcelona", style = t.displaySmall, color = MatchlyColors.TextPrimary)
            Text("Headline 22 · Następny mecz", style = t.headlineSmall, color = MatchlyColors.TextPrimary)
            Text("Title 16 · Odra Opole", style = t.titleMedium, color = MatchlyColors.TextPrimary)
            Text("Body 14 · niedz., 6 gru · 20:00 · Canal+ Sport", style = t.bodyMedium, color = MatchlyColors.TextSecondary)
            Text("Label 12 · LA LIGA · ĄĆĘŁŃÓŚŹŻ", style = t.labelMedium, color = MatchlyColors.Gold)
        }

        // Przyciski
        MatchlySectionTitle("Przyciski")
        Row(horizontalArrangement = Arrangement.spacedBy(MatchlySpacing.s)) {
            MatchlySecondaryButton("Anuluj", onClick = {}, modifier = Modifier.weight(1f))
            MatchlyPrimaryButton("Zapisz", onClick = {}, modifier = Modifier.weight(1f))
        }
        MatchlyPrimaryButton("Dodaj mecz", onClick = {}, icon = MatchlyIcons.Add, modifier = Modifier.fillMaxWidth())
        MatchlyPrimaryButton("Niedostępne", onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth())

        // Karta meczu (przykład)
        MatchlySectionTitle("Karta", icon = MatchlyIcons.Football, action = { MatchlyPremiumBadge() })
        MatchlyCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
            Text("FC BARCELONA · LA LIGA", style = MaterialTheme.typography.labelSmall, color = MatchlyColors.TextSecondary)
            Spacer(Modifier.height(MatchlySpacing.xxs))
            Text("FC Barcelona vs Atlético", style = MaterialTheme.typography.titleLarge, color = MatchlyColors.TextPrimary)
            Spacer(Modifier.height(MatchlySpacing.xs))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MatchlyIcon(MatchlyIcons.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(MatchlySpacing.xxs))
                Text("niedz., 6 gru", style = MaterialTheme.typography.bodyMedium, color = MatchlyColors.TextSecondary)
                Spacer(Modifier.width(MatchlySpacing.s))
                MatchlyIcon(MatchlyIcons.Schedule, contentDescription = null, tint = MatchlyColors.Gold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(MatchlySpacing.xxs))
                Text("20:00", style = MaterialTheme.typography.titleMedium, color = MatchlyColors.Gold)
            }
        }

        // Lista i przełączniki
        MatchlySectionTitle("Lista i przełączniki")
        MatchlyCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(MatchlySpacing.xs)) {
            MatchlyListItem("Odra Opole", subtitle = "1 Liga", icon = MatchlyIcons.Football,
                trailing = { MatchlyIcon(MatchlyIcons.ChevronRight, contentDescription = null) }, onClick = {})
            HorizontalDivider(color = MatchlyColors.Border)
            MatchlyListItem("Kanał TV", subtitle = "Nazwa stacji w widżecie", icon = MatchlyIcons.Tv,
                trailing = { MatchlySwitch(switchA, { switchA = it }) })
            HorizontalDivider(color = MatchlyColors.Border)
            MatchlyListItem("Lokalizacja", subtitle = "Miasto i stadion", icon = MatchlyIcons.Stadium,
                trailing = { MatchlySwitch(switchB, { switchB = it }) })
        }

        // Formularz
        MatchlySectionTitle("Formularz")
        MatchlyTextField(value = field, onValueChange = { field = it }, label = "Nazwa drużyny", placeholder = "np. Legia Warszawa", required = true)
        MatchlyTextField(value = "", onValueChange = {}, label = "Skrót (3 litery)", placeholder = "np. LEG", error = "Podaj skrót drużyny")

        // Ikony
        MatchlySectionTitle("Ikony")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MatchlySpacing.s), verticalArrangement = Arrangement.spacedBy(MatchlySpacing.s)) {
            listOf(MatchlyIcons.Home, MatchlyIcons.Teams, MatchlyIcons.Calendar, MatchlyIcons.Settings, MatchlyIcons.Info,
                MatchlyIcons.Lock, MatchlyIcons.Premium, MatchlyIcons.Favorite, MatchlyIcons.FavoriteFilled, MatchlyIcons.Star,
                MatchlyIcons.Search, MatchlyIcons.Plane, MatchlyIcons.Bus, MatchlyIcons.Car, MatchlyIcons.Stadium,
                MatchlyIcons.Tv, MatchlyIcons.Widgets, MatchlyIcons.Language, MatchlyIcons.Refresh, MatchlyIcons.Edit,
                MatchlyIcons.Delete, MatchlyIcons.More).forEach { MatchlyIconBadge(it) }
        }

        // Stany
        MatchlySectionTitle("Stany: pusty, ładowanie, błąd")
        MatchlyCard(modifier = Modifier.fillMaxWidth()) {
            MatchlyEmptyState(MatchlyIcons.Calendar, "Brak meczów", message = "Dodaj pierwszy mecz swojej drużyny.",
                actionText = "Dodaj mecz", onAction = {})
        }
        MatchlyCard(modifier = Modifier.fillMaxWidth()) { MatchlyLoadingState(message = "Pobieranie meczów…") }
        MatchlyErrorState("Nie udało się pobrać meczów", message = "Sprawdź połączenie z internetem.",
            retryText = "Spróbuj ponownie", onRetry = {})

        Spacer(Modifier.height(MatchlySpacing.xxl))
    }
}

@Composable
private fun Swatch(name: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(96.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(MatchlyRadius.m))
                .background(color)
                .border(1.dp, MatchlyColors.Border, RoundedCornerShape(MatchlyRadius.m))
        )
        Text(name, style = MaterialTheme.typography.labelSmall, color = MatchlyColors.TextSecondary,
            modifier = Modifier.padding(top = MatchlySpacing.xxs))
    }
}
