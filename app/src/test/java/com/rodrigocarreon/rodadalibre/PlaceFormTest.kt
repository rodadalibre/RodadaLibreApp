package com.rodrigocarreon.rodadalibre

import com.rodrigocarreon.rodadalibre.data.model.PlaceType
import com.rodrigocarreon.rodadalibre.domain.model.PlaceForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceFormTest {
    private val form = PlaceForm(
        type = PlaceType.RESTROOM,
        name = " Parián ",
        description = "  ",
        schedule = "10:00 - 22:00",
        capacity = "5",
        cost = "8,50",
        latitude = 21.88,
        longitude = -102.29
    )

    @Test
    fun requiredFieldsMustBePresent() {
        assertNotNull(form.toRequest())
        assertNull(form.copy(type = null).toRequest())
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
    fun categoryIdsMatchTheBackendSeeder() {
        val ids = listOf(PlaceType.STATION, PlaceType.WORKSHOP, PlaceType.STORE, PlaceType.RESTROOM)
            .map { form.copy(type = it).toRequest()!!.categoryId }
        assertEquals(listOf(1, 2, 3, 4), ids)
    }
}
