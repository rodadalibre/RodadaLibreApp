package com.rodrigocarreon.rodadalibre

import com.rodrigocarreon.rodadalibre.data.model.formatContributionDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.TimeZone

class ContributionTest {
    private val mexico = TimeZone.getTimeZone("America/Mexico_City")

    @Test
    fun dateIsShownInThePhonesTimeZone() {
        assertEquals("23 dic 2026", formatContributionDate("2026-12-23T18:30:00+00:00", mexico))
        // Past midnight in UTC, still the day before in Mexico
        assertEquals("23 dic 2026", formatContributionDate("2026-12-24T02:00:00+00:00", mexico))
    }

    @Test
    fun unreadableDateIsLeftOut() {
        assertNull(formatContributionDate("ayer", mexico))
    }
}
