package com.rodrigocarreon.rodadalibre

import com.rodrigocarreon.rodadalibre.data.model.PhotoItem
import com.rodrigocarreon.rodadalibre.data.model.PlaceModel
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

    private fun place(schedule: String?) = PlaceModel(
        id = 7, type = PlaceType.RESTROOM, name = "Parián", description = null, schedule = schedule,
        cost = 10.0, capacity = null, latitude = 21.88, longitude = -102.29,
        photoItems = listOf(PhotoItem(1, "https://fotos/a.jpg"), PhotoItem(2, "https://fotos/b.jpg"))
    )

    @Test
    fun editFormStartsWithThePlace() {
        val edit = PlaceForm.from(place("9:00 - 21:30"))
        assertEquals("09:00", edit.opensAt)
        assertEquals("21:30", edit.closesAt)
        assertEquals("10", edit.cost)
        assertEquals(listOf("https://fotos/a.jpg", "https://fotos/b.jpg"), edit.photos)
        // Nothing changed: no photos to upload or remove
        assertEquals(emptyList<String>(), edit.newPhotos)
        assertNull(edit.toRequest()!!.removePhotoIds)
    }

    @Test
    fun editSendsOnlyTheChangedPhotos() {
        val edit = PlaceForm.from(place(null)).let { it.copy(photos = it.photos - "https://fotos/a.jpg" + "content://new") }
        assertEquals(listOf("content://new"), edit.newPhotos)
        assertEquals(listOf(1), edit.toRequest()!!.removePhotoIds)
    }

    @Test
    fun oldFreeTextScheduleIsKeptUntilChanged() {
        val edit = PlaceForm.from(place("Lunes a viernes"))
        assertEquals("Lunes a viernes", edit.toRequest()!!.schedule)
        assertEquals("08:00 - 18:00", edit.copy(opensAt = "08:00", closesAt = "18:00").toRequest()!!.schedule)
        assertNull(edit.copy(oldSchedule = "").toRequest()!!.schedule)
    }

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
