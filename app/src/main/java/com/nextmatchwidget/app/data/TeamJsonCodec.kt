package com.nextmatchwidget.app.data

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * Kodowanie własnych drużyn i meczów do JSON-a w SharedPreferences.
 *
 * Format (nazwy i kolejność pól) jest taki sam jak w wersji 1.0.0, ale teksty są
 * teraz poprawnie escapowane, więc nazwy z cudzysłowem lub backslashem nie psują zapisu.
 *
 * Odczyt: najpierw zwykły parser JSON. Jeśli dane z wersji 1.0.0 są niepoprawnym
 * JSON-em (np. nazwa z cudzysłowem), używamy starego parsera regex — wynik jest
 * wtedy identyczny jak w 1.0.0, więc użytkownik niczego nie traci.
 *
 * Bez refleksji (ręczne mapowanie), więc R8/ProGuard nie zmienia nazw pól.
 */
object TeamJsonCodec {

    // ── Drużyny ───────────────────────────────────────────────

    fun encodeTeams(teams: List<Team>): String {
        val array = JsonArray()
        teams.forEach { t ->
            array.add(JsonObject().apply {
                addProperty("id", t.id)
                addProperty("name", t.name)
                addProperty("shortName", t.shortName)
                addProperty("league", t.league)
                addProperty("country", t.country)
                addProperty("csvUri", t.csvUri ?: "")
            })
        }
        return array.toString()
    }

    fun decodeTeams(json: String): List<Team> {
        if (json.isBlank()) return emptyList()
        return try {
            JsonParser.parseString(json).asJsonArray.mapNotNull { element ->
                try {
                    val o = element.asJsonObject
                    Team(
                        id = o.get("id").asInt,
                        name = o.get("name").asString,
                        shortName = o.get("shortName").asString,
                        league = o.get("league").asString,
                        country = o.get("country")?.asString ?: "",
                        type = TeamType.CUSTOM,
                        csvUri = o.get("csvUri")?.asString?.ifEmpty { null }
                    )
                } catch (e: Exception) { null }
            }
        } catch (e: Exception) {
            decodeTeamsLegacy(json)
        }
    }

    internal fun decodeTeamsLegacy(json: String): List<Team> = try {
        val pattern = Regex(""""id":(\d+).*?"name":"([^"]+)".*?"shortName":"([^"]+)".*?"league":"([^"]+)".*?"country":"([^"]*)".*?"csvUri":"([^"]*)"""")
        pattern.findAll(json).map { m ->
            Team(
                id = m.groupValues[1].toIntOrNull() ?: 0,
                name = m.groupValues[2], shortName = m.groupValues[3],
                league = m.groupValues[4], country = m.groupValues[5],
                type = TeamType.CUSTOM,
                csvUri = m.groupValues[6].ifEmpty { null }
            )
        }.toList()
    } catch (e: Exception) { emptyList() }

    // ── Mecze ─────────────────────────────────────────────────

    fun encodeMatches(matches: List<CustomMatch>): String {
        val array = JsonArray()
        matches.forEach { m ->
            array.add(JsonObject().apply {
                addProperty("id", m.id)
                addProperty("homeTeam", m.homeTeam)
                addProperty("awayTeam", m.awayTeam)
                addProperty("date", m.date)
                addProperty("time", m.time)
                addProperty("competition", m.competition)
                addProperty("tvChannel", m.tvChannel)
                addProperty("teamId", m.teamId)
            })
        }
        return array.toString()
    }

    fun decodeMatches(json: String): List<CustomMatch> {
        if (json.isBlank()) return emptyList()
        return try {
            JsonParser.parseString(json).asJsonArray.mapNotNull { element ->
                try {
                    val o = element.asJsonObject
                    CustomMatch(
                        id = o.get("id").asLong,
                        homeTeam = o.get("homeTeam").asString,
                        awayTeam = o.get("awayTeam").asString,
                        date = o.get("date").asString,
                        time = o.get("time").asString,
                        competition = o.get("competition").asString,
                        tvChannel = o.get("tvChannel").asString,
                        teamId = o.get("teamId").asInt
                    )
                } catch (e: Exception) { null }
            }
        } catch (e: Exception) {
            decodeMatchesLegacy(json)
        }
    }

    internal fun decodeMatchesLegacy(json: String): List<CustomMatch> = try {
        val pattern = Regex(""""id":(\d+).*?"homeTeam":"([^"]+)".*?"awayTeam":"([^"]+)".*?"date":"([^"]+)".*?"time":"([^"]+)".*?"competition":"([^"]+)".*?"tvChannel":"([^"]+)".*?"teamId":(\d+)""")
        pattern.findAll(json).map { m ->
            CustomMatch(
                id = m.groupValues[1].toLongOrNull() ?: 0,
                homeTeam = m.groupValues[2],
                awayTeam = m.groupValues[3],
                date = m.groupValues[4],
                time = m.groupValues[5],
                competition = m.groupValues[6],
                tvChannel = m.groupValues[7],
                teamId = m.groupValues[8].toIntOrNull() ?: 0
            )
        }.toList()
    } catch (e: Exception) { emptyList() }
}
