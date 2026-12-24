package com.rodrigocarreon.rodadalibre

import com.rodrigocarreon.rodadalibre.data.model.formatContributionDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class ContributionTest {
    private val mexico = TimeZone.getTimeZone("America/Mexico_City")
    // 23 dic 2026, 8 pm in Mexico
    private val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).parse("2026-12-24T02:00:00+00:00")!!

    private fun format(iso: String) = formatContributionDate(iso, now, mexico)

    @Test
    fun recentDatesAreRelative() {
        // Past midnight in UTC, still the same day in Mexico
        assertEquals("Hoy", format("2026-12-24T01:00:00+00:00"))
        assertEquals("Ayer", format("2026-12-22T18:30:00+00:00"))
        assertEquals("Hace 6 días", format("2026-12-17T18:30:00+00:00"))
    }

    @Test
    fun olderDatesShowTheDay() {
        assertEquals("16 dic 2026", format("2026-12-16T18:30:00+00:00"))
    }

    @Test
    fun unreadableDateIsLeftOut() {
        assertNull(format("ayer"))
    }
}
