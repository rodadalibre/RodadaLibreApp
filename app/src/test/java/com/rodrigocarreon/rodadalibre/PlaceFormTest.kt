package com.rodrigocarreon.rodadalibre

import com.rodrigocarreon.rodadalibre.data.model.PlaceType
import com.rodrigocarreon.rodadalibre.domain.model.PlaceForm
import com.rodrigocarreon.rodadalibre.domain.model.scheduleTo12Hour
import com.rodrigocarreon.rodadalibre.domain.model.to12Hour
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceFormTest {
    private val form = PlaceForm(
        type = PlaceType.RESTROOM,
        name = " Parián ",
        description = "  ",
        opensAt = "10:00",
        closesAt = "22:00",
        capacity = "5",
        cost = "8,50",
        latitude = 21.88,
        longitude = -102.29
    )

    @Test
    fun requiredFieldsMustBePresent() {
        assertNotNull(form.toRequest())
        assertNull(form.copy(name = "  ").toRequest())
        assertNull(form.copy(latitude = null).toRequest())
    }

    @Test
    fun cleansTextAndKeepsOnlyTheFieldsOfTheType() {
        val restroom = form.toRequest()!!
        assertEquals("Parián", restroom.name)
        assertNull(restroom.description)
        assertEquals(8.5, restroom.cost!!, 0.0)
        assertEquals("10:00 - 22:00", restroom.schedule)
        assertNull(restroom.capacity)

        val station = form.copy(type = PlaceType.STATION).toRequest()!!
        assertEquals(5, station.capacity)
        assertNull(station.schedule)
        assertNull(station.cost)
    }

    @Test
    fun scheduleNeedsBothHoursOrNone() {
        assertNull(form.copy(closesAt = "").toRequest())
        assertNull(form.copy(opensAt = "").toRequest())
        val noSchedule = form.copy(opensAt = "", closesAt = "").toRequest()
        assertNotNull(noSchedule)
        assertNull(noSchedule!!.schedule)
        // A station has no schedule, so a leftover hour must not block it
        assertNotNull(form.copy(type = PlaceType.STATION, closesAt = "").toRequest())
    }

    @Test
    fun showsTimesIn12Hours() {
        val shown = listOf("00:00", "09:05", "12:00", "21:30").map(::to12Hour)
        assertEquals(listOf("12:00 am", "9:05 am", "12:00 pm", "9:30 pm"), shown)

        assertEquals("10:00 am - 9:00 pm", scheduleTo12Hour("10:00 - 21:00"))
        assertEquals("Lun a Vie 10:00 - 21:00", scheduleTo12Hour("Lun a Vie 10:00 - 21:00"))
        assertEquals("24 horas", scheduleTo12Hour("24 horas"))
    }

    @Test
    fun categoryIdsMatchTheBackendSeeder() {
        val ids = listOf(PlaceType.STATION, PlaceType.WORKSHOP, PlaceType.STORE, PlaceType.RESTROOM)
            .map { form.copy(type = it).toRequest()!!.categoryId }
        assertEquals(listOf(1, 2, 3, 4), ids)
    }
}
