package com.nextmatchwidget.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.nextmatchwidget.app.data.OnboardingPreferences
import com.nextmatchwidget.app.ui.MatchlyApp
import com.nextmatchwidget.app.ui.screens.OnboardingScreen
import com.nextmatchwidget.app.ui.theme.MatchlyTheme
import kotlinx.coroutines.launch

// ── Activity ──────────────────────────────────────────────────
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.google.android.gms.ads.MobileAds.initialize(this) {}

        // Wyłącz edge-to-edge — content nie wchodzi pod status bar
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, true)

        lifecycleScope.launch {
            try {
                com.nextmatchwidget.app.repository.MatchRepository.fetchAndCacheWCTeams(this@MainActivity)
            } catch (e: Exception) { }
        }
        setContent {
            MatchlyTheme {
                // Onboarding 2.0 — raz, przed główną aplikacją
                var showOnboarding by remember { mutableStateOf(!OnboardingPreferences.isDone(this)) }
                if (showOnboarding) {
                    OnboardingScreen(onFinish = {
                        OnboardingPreferences.setDone(this)
                        showOnboarding = false
                    })
                } else {
                    MatchlyApp()
                }
            }
        }
    }

    // Po wyjściu z aplikacji odśwież mecz na ekranie blokady (np. po zmianie drużyny)
    override fun onStart() {
        super.onStart()
        com.nextmatchwidget.app.lockscreen.NextMatchLockScreen.refreshNow(this)
    }

    override fun onStop() {
        super.onStop()
        com.nextmatchwidget.app.lockscreen.NextMatchLockScreen.refreshNow(this)
    }

    override fun attachBaseContext(newBase: Context) {
        val lang = newBase.getSharedPreferences("matchly_settings", Context.MODE_PRIVATE)
            .getString("language", "pl") ?: "pl"
        val locale = java.util.Locale(lang)
        java.util.Locale.setDefault(locale)
        val config = newBase.resources.configuration
        config.setLocale(locale)
        val context = newBase.createConfigurationContext(config)
        super.attachBaseContext(context)
    }
}
