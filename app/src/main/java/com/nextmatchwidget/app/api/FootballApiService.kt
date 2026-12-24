package com.nextmatchwidget.app.api

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Query

const val API_KEY = "663a4e3dfc984989bb125c9b08ae888b"
//private val API_KEY = BuildConfig.FOOTBALL_API_KEY
const val BASE_URL = "https://api.football-data.org/v4/"

interface FootballApiService {

    @Headers("X-Auth-Token: $API_KEY")
    @GET("teams/{teamId}/matches")
    suspend fun getTeamMatches(
        @Path("teamId") teamId: Int,
        @Query("status") status: String = "SCHEDULED",
        @Query("limit") limit: Int = 5
    ): MatchesResponse

    /** Wszystkie mecze drużyny w przedziale dat (jedno zapytanie zamiast trzech: trwający, przerwa, najbliższy). */
    @Headers("X-Auth-Token: $API_KEY")
    @GET("teams/{teamId}/matches")
    suspend fun getTeamMatchesInRange(
        @Path("teamId") teamId: Int,
        @Query("dateFrom") dateFrom: String,
        @Query("dateTo") dateTo: String
    ): MatchesResponse

    @Headers("X-Auth-Token: $API_KEY")
    @GET("competitions/WC/teams")
    suspend fun getWorldCupTeams(): CompetitionTeamsResponse
}

data class MatchesResponse(
    val matches: List<ApiMatch>
)

data class CompetitionTeamsResponse(
    val teams: List<ApiTeam>
)

data class ApiMatch(
    val id: Long,
    val utcDate: String,
    val status: String,
    val matchday: Int?,           // Numer kolejki (np. 28) — może być null w pucharach
    val stage: String?,           // Faza turnieju (np. "QUARTER_FINALS", "GROUP_STAGE")
    val group: String?,           // Grupa (np. "GROUP_A") — dla turniejów grupowych
    val competition: ApiCompetition,
    @SerializedName("homeTeam") val homeTeam: ApiTeam,
    @SerializedName("awayTeam") val awayTeam: ApiTeam,
    val score: ApiScore
)

data class ApiCompetition(
    val id: Int,
    val name: String
)

data class ApiTeam(
    val id: Int,
    val name: String,
    val shortName: String,
    val tla: String
)

data class ApiScore(
    val fullTime: ApiScoreDetail,
    val halfTime: ApiScoreDetail
)

data class ApiScoreDetail(
    val home: Int?,
    val away: Int?
)


object FootballApiClient {
    val service: FootballApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FootballApiService::class.java)
    }
}

// Helper — tłumaczenie nazwy turnieju na czytelny tekst
fun translateCompetition(competition: String?, lang: String = "pl"): String? {
    val translations = mapOf(
        "FIFA World Cup"    to Pair("Mistrzostwa Świata FIFA 2026",  "FIFA World Cup 2026")
    )
    val key = competition ?: return null
    val pair = translations[key] ?: return competition
    return if (lang == "en") pair.second else pair.first
}

// Helper — tłumaczenie fazy turnieju na czytelny tekst
fun translateStage(stage: String?, lang: String = "pl"): String? {
    if (stage == null || stage == "REGULAR_SEASON" || stage == "LEAGUE_STAGE") return null
    val en = lang == "en"
    return when (stage.uppercase()) {

        // ── Fazy grupowe ──────────────────────────────────────
        "GROUP_STAGE"              -> if (en) "Group Stage"      else "Faza grupowa"
        "PRELIMINARY_ROUND"        -> if (en) "Preliminary"      else "Runda wstępna"

        // ── Eliminacje (Champions League, Europa League) ──────
        "1ST_QUALIFYING_ROUND"     -> if (en) "Qualifying round 1"    else "Eliminacje runda 1"
        "2ND_QUALIFYING_ROUND"     -> if (en) "Qualifying round 2"    else "Eliminacje runda 2"
        "3RD_QUALIFYING_ROUND"     -> if (en) "Qualifying round 3"    else "Eliminacje runda 3"
        "PLAY_OFF_ROUND",
        "PLAYOFFS",
        "PLAYOFF_ROUND_ONE"        -> if (en) "Play-off"         else "Play-off"
        "PLAYOFF_ROUND_TWO"        -> if (en) "Play-off R2"      else "Play-off R2"

        // ── Fazy pucharowe
        // LAST_32 = 32 drużyny grają → 16 awansuje = 1/16 finału
        "LAST_64",
        "ROUND_OF_64"              -> if (en) "1/32 finals"      else "1/32 finału"
        "LAST_32",
        "ROUND_OF_32"              -> if (en) "1/16 finals"      else "1/16 finału"
        "LAST_16",
        "ROUND_OF_16"              -> if (en) "1/8 finals"       else "1/8 finału"
        "LAST_8",
        "QUARTER_FINALS"           -> if (en) "Quarter-finals"   else "Ćwierćfinał"
        "LAST_4",
        "SEMI_FINALS"              -> if (en) "Semi-finals"      else "Półfinał"
        "LAST_2"                   -> if (en) "Semi-finals"      else "Półfinał"
        "THIRD_PLACE"              -> if (en) "3rd place"        else "O 3. miejsce"
        "FINAL"                    -> if (en) "Final"            else "Finał"

        else -> stage
    }
}