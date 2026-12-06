package com.nextmatchwidget.app.screenshots

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.nextmatchwidget.app.data.CustomMatch
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.data.Team
import com.nextmatchwidget.app.data.TeamType
import com.nextmatchwidget.app.data.ALL_TEAMS
import com.nextmatchwidget.app.data.saveCustomMatches
import com.nextmatchwidget.app.data.saveCustomTeams
import com.nextmatchwidget.app.data.saveTeamId
import com.nextmatchwidget.app.data.saveTeamType
import com.nextmatchwidget.app.model.Match
import com.nextmatchwidget.app.model.MatchStatus
import com.nextmatchwidget.app.repository.MatchResult
import com.nextmatchwidget.app.ui.components.MatchlyBottomBar
import com.nextmatchwidget.app.ui.components.MatchlyTab
import com.nextmatchwidget.app.ui.screens.HomeScreen
import com.nextmatchwidget.app.ui.screens.MatchesScreen
import com.nextmatchwidget.app.ui.screens.MoreScreen
import com.nextmatchwidget.app.ui.screens.OnboardingScreen
import com.nextmatchwidget.app.ui.screens.SettingsScreen
import com.nextmatchwidget.app.ui.screens.TeamsScreen
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyTheme
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Zrzuty ekranów do README. Uruchamiane tylko na żądanie:
 *   ./gradlew testDebugUnitTest -Pscreenshots=true --tests "*ScreenshotTest*"
 * Pliki trafiają do docs/screenshots/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "pl-w393dp-h851dp-xhdpi")
class ScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val barcelona = ALL_TEAMS.first { it.id == 81 }
    private val odra = Team(123456, "Odra Opole", "ODR", "1 Liga", "🏳️", TeamType.CUSTOM)

    @Before
    fun setUp() {
        assumeTrue(System.getProperty("matchly.screenshots") == "true")
        Locale.setDefault(Locale("pl"))
        MatchPreferences.setAppLanguage(context, "pl")
        saveTeamId(context, barcelona.id)
        saveTeamType(context, TeamType.CLUB)
        saveCustomTeams(context, listOf(odra))
        saveCustomMatches(context, odra.id, listOf(
            CustomMatch(1, "Odra Opole", "Wisła Płock", dateIn(6), "18:00", "1 Liga", "Polsat Sport 2", odra.id),
            CustomMatch(2, "Ruch Chorzów", "Odra Opole", dateIn(13), "20:30", "1 Liga", "TVP Sport", odra.id),
            CustomMatch(3, "Odra Opole", "Stal Rzeszów", dateIn(20), "15:00", "Puchar Polski", "-", odra.id),
        ))
    }

    private fun dateIn(days: Int): String {
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.time)
    }

    private fun sampleMatch(): Match {
        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            add(Calendar.DAY_OF_YEAR, 2); set(Calendar.HOUR_OF_DAY, 19); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }
        val utc = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        return Match(1, "FC Barcelona", "Atlético Madrid", utc.format(c.time), "Primera Division", MatchStatus.SCHEDULED)
    }

    @Composable
    private fun WithTabs(tab: MatchlyTab, content: @Composable () -> Unit) {
        MatchlyTheme {
            Column(Modifier.fillMaxSize().background(MatchlyColors.Background)) {
                Box(Modifier.weight(1f)) { content() }
                MatchlyBottomBar(selected = tab, onSelect = {})
            }
        }
    }

    private fun capture(name: String, content: @Composable () -> Unit) {
        composeRule.setContent(content)
        composeRule.waitForIdle()
        // Rysowanie widoku do bitmapy (captureToImage/PixelCopy nie działa stabilnie w Robolectric)
        val view = composeRule.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File(System.getProperty("matchly.screenshotDir") ?: "build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun onboarding() = capture("01-onboarding") {
        MatchlyTheme { OnboardingScreen(onFinish = {}) }
    }

    @Test fun home() = capture("02-start") {
        WithTabs(MatchlyTab.START) {
            HomeScreen(
                favoriteTeam = barcelona,
                customTeams = listOf(odra),
                onNavigateToTeams = {}, onAddCustomTeam = {}, onNavigateToMatches = {}, onNavigateToSettings = {},
                loadNextMatch = { MatchResult.Success(sampleMatch()) }
            )
        }
    }

    @Test fun teams() = capture("03-druzyny") {
        WithTabs(MatchlyTab.TEAMS) {
            TeamsScreen(
                favoriteTeam = barcelona, customTeams = listOf(odra),
                onTeamSelected = {}, onTeamRemoved = {}, onCustomTeamAdded = {}
            )
        }
    }

    @Test fun matches() = capture("04-mecze") {
        WithTabs(MatchlyTab.MATCHES) { MatchesScreen(customTeams = listOf(odra)) }
    }

    @Test fun settings() = capture("05-ustawienia") {
        WithTabs(MatchlyTab.MORE) { SettingsScreen(onBack = {}) }
    }

    @Test fun more() = capture("06-wiecej") {
        WithTabs(MatchlyTab.MORE) {
            MoreScreen(onOpenSettings = {}, onOpenPremium = {}, onOpenAbout = {}, onOpenPrivacy = {})
        }
    }
}
