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
    val translations = mapOf(
        "GROUP_STAGE"    to Pair("Faza grupowa",  "Group stage"),
        "ROUND_OF_16"    to Pair("1/8 finału",    "Round of 16"),
        "QUARTER_FINALS" to Pair("Ćwierć finał",  "Quarter-finals"),
        "SEMI_FINALS"    to Pair("Półfinał",      "Semi-finals"),
        "FINAL"          to Pair("Finał",         "Final"),
        "PLAYOFFS"       to Pair("Play-off",      "Play-off"),
        "REGULAR_SEASON" to Pair(null.toString(), null.toString())
    )
    val key = stage?.uppercase() ?: return null
    if (key == "REGULAR_SEASON") return null
    val pair = translations[key] ?: return stage
    return if (lang == "en") pair.second else pair.first
}