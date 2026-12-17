package com.nextmatchwidget.app.repository

import com.nextmatchwidget.app.model.Match
import com.nextmatchwidget.app.model.MatchStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class MergeWithManualTest {
    private fun m(id: Long, date: String, status: MatchStatus = MatchStatus.SCHEDULED) =
        Match(id, "FC Barcelona", "Rywal $id", date, "Comp", status)

    private val league = m(1, "2026-12-20T15:15:00Z")
    private val cup = m(2, "2026-12-16T20:00:00Z")

    @Test fun noManualKeepsApi() =
        assertEquals(MatchResult.Success(league), MatchRepository.mergeWithManual(MatchResult.Success(league), null))

    @Test fun earlierManualWins() =
        assertEquals(MatchResult.Success(cup), MatchRepository.mergeWithManual(MatchResult.Success(league), cup))

    @Test fun earlierApiWins() {
        val lateCup = m(3, "2027-01-07T20:00:00Z")
        assertEquals(MatchResult.Success(league), MatchRepository.mergeWithManual(MatchResult.Success(league), lateCup))
    }

    @Test fun liveApiMatchHasPriority() {
        val live = m(4, "2026-12-21T20:00:00Z", MatchStatus.LIVE)
        assertEquals(MatchResult.Success(live), MatchRepository.mergeWithManual(MatchResult.Success(live), cup))
    }

    @Test fun apiErrorFallsBackToManual() =
        assertEquals(MatchResult.Success(cup), MatchRepository.mergeWithManual(MatchResult.Error("NO_MATCHES"), cup))

    @Test fun offlineUsesEarlierOfCacheAndManual() =
        assertEquals(MatchResult.NoInternet(cup), MatchRepository.mergeWithManual(MatchResult.NoInternet(league), cup))

    @Test fun offlineWithoutCacheUsesManual() =
        assertEquals(MatchResult.NoInternet(cup), MatchRepository.mergeWithManual(MatchResult.NoInternet(null), cup))
}
