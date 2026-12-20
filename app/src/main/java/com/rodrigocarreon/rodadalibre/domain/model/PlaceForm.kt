package com.rodrigocarreon.rodadalibre.domain.model

import com.rodrigocarreon.rodadalibre.data.model.CreatePlaceRequest
import com.rodrigocarreon.rodadalibre.data.model.PlaceType
import com.rodrigocarreon.rodadalibre.data.model.categoryId
import java.io.Serializable

val PlaceType.hasSchedule get() = this == PlaceType.STORE || this == PlaceType.WORKSHOP || this == PlaceType.RESTROOM
val PlaceType.hasCapacity get() = this == PlaceType.STATION
val PlaceType.hasCost get() = this == PlaceType.RESTROOM

/** "21:05" as "9:05 pm". */
fun to12Hour(time: String): String {
    val (hour, minute) = time.split(':')
    val h = hour.toInt()
    return "${if (h % 12 == 0) 12 else h % 12}:$minute ${if (h < 12) "am" else "pm"}"
}

private val HourRange = Regex("""([01]?\d|2[0-3]):[0-5]\d - ([01]?\d|2[0-3]):[0-5]\d""")

/** "10:00 - 21:00" as "10:00 am - 9:00 pm". Any other text, which the backend allows, stays as it is. */
fun scheduleTo12Hour(schedule: String): String =
    if (HourRange.matches(schedule)) schedule.split(" - ").joinToString(" - ", transform = ::to12Hour) else schedule

/** What the user has typed so far. Serializable so the screen can save it across process death. */
data class PlaceForm(
    val type: PlaceType = PlaceType.STATION,
    val name: String = "",
    val description: String = "",
    // "HH:mm" in 24 hours, like the schedules the backend already has, or empty while not chosen
    val opensAt: String = "",
    val closesAt: String = "",
    val capacity: String = "",
    val cost: String = "",
    val photos: List<String> = emptyList(),
    val latitude: Double? = null,
    val longitude: Double? = null
) : Serializable {
    /** Only one of the two hours is chosen, so there is no valid schedule to send. */
    val isScheduleIncomplete get() = type.hasSchedule && opensAt.isEmpty() != closesAt.isEmpty()

    /** Null while a required field is missing or the schedule is incomplete. Fields of another type, typed before changing it, are left out. */
    fun toRequest(): CreatePlaceRequest? {
        if (isScheduleIncomplete) return null
        return CreatePlaceRequest(
            categoryId = type.categoryId ?: return null,
            name = name.trim().ifEmpty { return null },
            description = description.trim().ifEmpty { null },
            schedule = "$opensAt - $closesAt".takeIf { type.hasSchedule && opensAt.isNotEmpty() },
            capacity = capacity.toIntOrNull().takeIf { type.hasCapacity },
            cost = cost.replace(',', '.').toDoubleOrNull().takeIf { type.hasCost },
            latitude = latitude ?: return null,
            longitude = longitude ?: return null
        )
    }
}
