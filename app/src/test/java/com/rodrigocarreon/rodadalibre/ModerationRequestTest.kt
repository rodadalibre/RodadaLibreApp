package com.rodrigocarreon.rodadalibre

import com.rodrigocarreon.rodadalibre.data.model.FieldChange
import com.rodrigocarreon.rodadalibre.data.model.ModerationRequest
import com.rodrigocarreon.rodadalibre.data.model.RequestAuthor
import com.rodrigocarreon.rodadalibre.data.model.authorName
import com.rodrigocarreon.rodadalibre.data.model.location
import com.rodrigocarreon.rodadalibre.data.model.previousLocation
import com.rodrigocarreon.rodadalibre.data.model.placeName
import com.rodrigocarreon.rodadalibre.data.model.requestChanges
import com.google.android.gms.maps.model.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModerationRequestTest {
    // As the API sends them: Gson reads numbers as Double, MySQL gives decimals as text
    private val current = mapOf(
        "category_id" to 4.0, "name" to "Parián", "description" to null, "schedule" to "10:00 - 21:00",
        "capacity" to null, "cost" to "8.00", "latitude" to "21.8800000", "longitude" to "-102.2900000"
    )

    private fun request(action: String, payload: Map<String, Any?>, current: Map<String, Any?>? = this.current) =
        ModerationRequest(
            id = 1, action = action, payload = payload, user = RequestAuthor("Ana", "López"), current = current,
            createdAt = "2026-12-23 18:30:00"
        )

    private fun changes(request: ModerationRequest) = requestChanges(request) { it.name }

    @Test
    fun editShowsOnlyWhatChanges() {
        val edit = request(
            "update",
            current + mapOf("schedule" to "10:00 - 22:00", "cost" to 8.0, "latitude" to 21.88, "longitude" to -102.29)
        )
        assertEquals(listOf(FieldChange("Horario", "10:00 am - 9:00 pm", "10:00 am - 10:00 pm")), changes(edit))
    }

    @Test
    fun editShowsAnEmptiedFieldAndAMovedPin() {
        val edit = request("update", current + mapOf("description" to "Junto al kiosco", "schedule" to null, "latitude" to 21.881))
        assertEquals(
            listOf(
                FieldChange("Descripción", null, "Junto al kiosco"),
                FieldChange("Horario", "10:00 am - 9:00 pm", null),
                FieldChange("Ubicación", "21.88000, -102.29000", "21.88100, -102.29000")
            ),
            changes(edit)
        )
    }

    @Test
    fun newPlaceShowsWhatItHas() {
        val create = request("create", mapOf("category_id" to 1.0, "name" to "Estación", "capacity" to 12.0, "latitude" to 1.0, "longitude" to 2.0), current = null)
        assertEquals(
            listOf(
                FieldChange("Tipo", null, "STATION"),
                FieldChange("Nombre", null, "Estación"),
                FieldChange("Capacidad", null, "12"),
                FieldChange("Ubicación", null, "1.00000, 2.00000")
            ),
            changes(create)
        )
        assertEquals("Estación", create.placeName)
    }

    @Test
    fun mapShowsTheNewPointAndTheOldOneOnlyWhenItMoves() {
        val moved = request("update", current + mapOf("latitude" to 21.881, "longitude" to -102.29))
        assertEquals(LatLng(21.881, -102.29), moved.location)
        assertEquals(LatLng(21.88, -102.29), moved.previousLocation)

        val same = request("update", current + mapOf("latitude" to 21.88, "longitude" to -102.29))
        assertNull(same.previousLocation)

        // A report shows where the place is
        assertEquals(LatLng(21.88, -102.29), request("delete", mapOf("reason" to null)).location)
        assertEquals("Ana L.", same.authorName)
    }

    @Test
    fun reportHasNoFieldsAndKeepsTheName() {
        val report = request("delete", mapOf("reason" to "Ya no existe", "name" to "Parián"))
        assertEquals(emptyList<FieldChange>(), changes(report))
        assertEquals("Parián", report.placeName)
    }
}
