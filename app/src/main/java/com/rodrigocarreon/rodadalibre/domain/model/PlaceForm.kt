package com.rodrigocarreon.rodadalibre.domain.model

import com.rodrigocarreon.rodadalibre.data.model.CreatePlaceRequest
import com.rodrigocarreon.rodadalibre.data.model.PlaceType
import com.rodrigocarreon.rodadalibre.data.model.categoryId
import java.io.Serializable

val PlaceType.hasSchedule get() = this == PlaceType.STORE || this == PlaceType.WORKSHOP || this == PlaceType.RESTROOM
val PlaceType.hasCapacity get() = this == PlaceType.STATION
val PlaceType.hasCost get() = this == PlaceType.RESTROOM

/** What the user has typed so far. Serializable so the screen can save it across process death. */
data class PlaceForm(
    val type: PlaceType? = null,
    val name: String = "",
    val description: String = "",
    val schedule: String = "",
    val capacity: String = "",
    val cost: String = "",
    val photos: List<String> = emptyList(),
    val latitude: Double? = null,
    val longitude: Double? = null
) : Serializable {
    /** Null while a required field is missing. Fields of another type, typed before changing it, are left out. */
    fun toRequest(): CreatePlaceRequest? {
        val type = type ?: return null
        return CreatePlaceRequest(
            categoryId = type.categoryId ?: return null,
            name = name.trim().ifEmpty { return null },
            description = description.trim().ifEmpty { null },
            schedule = schedule.trim().ifEmpty { null }.takeIf { type.hasSchedule },
            capacity = capacity.toIntOrNull().takeIf { type.hasCapacity },
            cost = cost.replace(',', '.').toDoubleOrNull().takeIf { type.hasCost },
            latitude = latitude ?: return null,
            longitude = longitude ?: return null
        )
    }
}
