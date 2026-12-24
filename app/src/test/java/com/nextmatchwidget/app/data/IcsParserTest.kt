package com.nextmatchwidget.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.TimeZone

class IcsParserTest {
    private val warsaw = TimeZone.getTimeZone("Europe/Warsaw")

    private val ics = """
        BEGIN:VCALENDAR
        VERSION:2.0
        BEGIN:VEVENT
        SUMMARY:Odra Opole - Wisła Kraków
        DTSTART:20270215T170000Z
        CATEGORIES:1 Liga
        END:VEVENT
        BEGIN:VEVENT
        SUMMARY:⚽ Ruch Chorzów vs Odra Opole (Puchar Polski)
        DTSTART;TZID=Europe/Warsaw:20270301T183000
        END:VEVENT
        BEGIN:VEVENT
        SUMMARY:Odra Opole 2 - 1 Arka
        DTSTART:20270310T
         180000Z
        END:VEVENT
        BEGIN:VEVENT
        SUMMARY:Trening
        DTSTART:20270311T100000Z
        END:VEVENT
        BEGIN:VEVENT
        SUMMARY:Odra - GKS
        DTSTART;VALUE=DATE:20270320
        END:VEVENT
        END:VCALENDAR
    """.trimIndent().replace("\n", "\r\n")

    @Test fun parsesEventsAndSkipsAllDay() {
        val events = IcsParser.parseEvents(ics)
        assertEquals(4, events.size)
    }

    @Test fun convertsToMatches() {
        val matches = IcsParser.toMatches(IcsParser.parseEvents(ics), "Liga", warsaw)
        assertEquals(3, matches.size)   // „Trening” bez dwóch drużyn pominięty
        with(matches[0]) {
            assertEquals("Odra Opole", homeTeam); assertEquals("Wisła Kraków", awayTeam)
            assertEquals("2027-02-15", date); assertEquals("18:00", time); assertEquals("1 Liga", competition)
        }
        with(matches[1]) {
            assertEquals("Ruch Chorzów", homeTeam); assertEquals("Odra Opole", awayTeam)
            assertEquals("18:30", time); assertEquals("Puchar Polski", competition)
        }
        with(matches[2]) {
            assertEquals("Odra Opole", homeTeam); assertEquals("Arka", awayTeam); assertEquals("19:00", time)
        }
    }

    @Test fun allDayHasNoStart() = assertNull(IcsParser.parseDate("20270320", "VALUE=DATE"))
}
