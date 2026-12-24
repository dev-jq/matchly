package com.nextmatchwidget.app.repository

import com.nextmatchwidget.app.model.Match
import com.nextmatchwidget.app.model.MatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PickDisplayMatchTest {
    private val now = MatchRepository.parseUtc("2026-12-20T12:00:00Z")!!
    private fun m(id: Long, date: String, status: MatchStatus = MatchStatus.SCHEDULED, hs: Int? = null, aw: Int? = null) =
        Match(id, "FC Barcelona", "Rywal $id", date, "Comp", status, hs, aw)

    private val finishedYesterdayEvening = m(1, "2026-12-20T01:00:00Z", MatchStatus.FINISHED, 2, 1)
    private val finishedLastWeek = m(2, "2026-12-13T20:00:00Z", MatchStatus.FINISHED, 0, 0)
    private val next = m(3, "2026-12-23T20:00:00Z")

    @Test fun liveHasPriority() {
        val live = m(4, "2026-12-20T11:00:00Z", MatchStatus.LIVE, 1, 0)
        assertEquals(live, MatchRepository.pickDisplayMatch(listOf(finishedYesterdayEvening, live, next), now))
    }

    @Test fun resultShownWithin12Hours() =
        assertEquals(finishedYesterdayEvening, MatchRepository.pickDisplayMatch(listOf(finishedYesterdayEvening, next), now))

    @Test fun oldResultIgnored() =
        assertEquals(next, MatchRepository.pickDisplayMatch(listOf(finishedLastWeek, next), now))

    @Test fun resultGivesWayToStartedNextMatch() {
        val startedByTime = m(5, "2026-12-20T11:30:00Z")
        assertEquals(startedByTime, MatchRepository.pickDisplayMatch(listOf(finishedYesterdayEvening, startedByTime), now))
    }

    @Test fun nothingToShow() =
        assertNull(MatchRepository.pickDisplayMatch(listOf(finishedLastWeek), now))

    @Test fun ttlLongForDistantMatch() =
        assertEquals(60 * 60_000L, MatchRepository.cacheTtlMs(listOf(next), now))

    @Test fun ttlShortAroundKickoff() =
        assertEquals(2 * 60_000L, MatchRepository.cacheTtlMs(listOf(m(6, "2026-12-20T12:20:00Z")), now))

    @Test fun ttlMatchDay() =
        assertEquals(15 * 60_000L, MatchRepository.cacheTtlMs(listOf(m(7, "2026-12-20T20:00:00Z")), now))

    @Test fun statusMapping() {
        assertEquals(MatchStatus.SCHEDULED, MatchRepository.parseStatus("TIMED"))
        assertEquals(MatchStatus.LIVE, MatchRepository.parseStatus("IN_PLAY"))
        assertEquals(MatchStatus.FINISHED, MatchRepository.parseStatus("AWARDED"))
    }
}
