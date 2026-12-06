package com.nextmatchwidget.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamJsonCodecTest {

    // Dokładnie taki zapis tworzyła wersja 1.0.0 (ręcznie sklejany JSON)
    private fun legacyTeamsJson(teams: List<Team>): String = teams.joinToString(",", "[", "]") { t ->
        """{"id":${t.id},"name":"${t.name}","shortName":"${t.shortName}","league":"${t.league}","country":"${t.country}","csvUri":"${t.csvUri ?: ""}"}"""
    }

    private fun legacyMatchesJson(matches: List<CustomMatch>): String = matches.joinToString(",", "[", "]") { m ->
        """{"id":${m.id},"homeTeam":"${m.homeTeam}","awayTeam":"${m.awayTeam}","date":"${m.date}","time":"${m.time}","competition":"${m.competition}","tvChannel":"${m.tvChannel}","teamId":${m.teamId}}"""
    }

    private val odra = Team(123456, "Odra Opole", "ODR", "1 Liga", "🏳️", TeamType.CUSTOM)
    private val legia = Team(98765, "Legia Warszawa", "LEG", "Własna liga", "🏳️", TeamType.CUSTOM)
    private val match = CustomMatch(1733480000000, "Odra Opole", "Wisła Płock", "2026-12-12", "18:00", "1 Liga", "Polsat Sport", 123456)

    @Test
    fun emptyInputGivesEmptyList() {
        assertTrue(TeamJsonCodec.decodeTeams("").isEmpty())
        assertTrue(TeamJsonCodec.decodeMatches("").isEmpty())
        assertTrue(TeamJsonCodec.decodeTeams("[]").isEmpty())
    }

    @Test
    fun legacyTeamsDecodeSameAsOldParser() {
        val json = legacyTeamsJson(listOf(odra, legia))
        assertEquals(TeamJsonCodec.decodeTeamsLegacy(json), TeamJsonCodec.decodeTeams(json))
        assertEquals(listOf(odra, legia), TeamJsonCodec.decodeTeams(json))
    }

    @Test
    fun legacyMatchesDecodeSameAsOldParser() {
        val json = legacyMatchesJson(listOf(match))
        assertEquals(TeamJsonCodec.decodeMatchesLegacy(json), TeamJsonCodec.decodeMatches(json))
        assertEquals(listOf(match), TeamJsonCodec.decodeMatches(json))
    }

    @Test
    fun brokenLegacyDataFallsBackToOldParser() {
        // Nazwa z cudzysłowem w 1.0.0 dawała niepoprawny JSON — wynik ma być taki jak dawniej
        val json = legacyTeamsJson(listOf(odra.copy(name = "Klub \"Orły\""), legia))
        assertEquals(TeamJsonCodec.decodeTeamsLegacy(json), TeamJsonCodec.decodeTeams(json))
    }

    @Test
    fun teamsRoundTripWithSpecialCharacters() {
        val teams = listOf(
            odra.copy(name = "Klub \"Orły\" \\ Śląsk", csvUri = "content://x/y.csv"),
            legia.copy(league = "Liga 'A' & <B>")
        )
        assertEquals(teams, TeamJsonCodec.decodeTeams(TeamJsonCodec.encodeTeams(teams)))
    }

    @Test
    fun matchesRoundTripWithSpecialCharacters() {
        val matches = listOf(match.copy(awayTeam = "\"Rywal\" \\ FC", tvChannel = "-"))
        assertEquals(matches, TeamJsonCodec.decodeMatches(TeamJsonCodec.encodeMatches(matches)))
    }

    @Test
    fun newFormatIsReadableByOldParserForPlainNames() {
        // Zapis bez znaków specjalnych pozostaje czytelny dla parsera z 1.0.0
        val teams = listOf(odra, legia)
        assertEquals(teams, TeamJsonCodec.decodeTeamsLegacy(TeamJsonCodec.encodeTeams(teams)))
        val matches = listOf(match)
        assertEquals(matches, TeamJsonCodec.decodeMatchesLegacy(TeamJsonCodec.encodeMatches(matches)))
    }
}
