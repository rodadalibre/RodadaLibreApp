package com.rodrigocarreon.rodadalibre.data.model

import com.google.gson.annotations.SerializedName
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** A place the user proposed, changed or reported, and how the review ended. */
data class Contribution(
    @SerializedName("id") val id: Int,
    // "create", "update" or "delete"
    @SerializedName("action") val action: String,
    // "pending", "approved" or "rejected"
    @SerializedName("status") val status: String,
    @SerializedName("place_name") val placeName: String?,
    // Null when the place was deleted or its type is new to the app
    @SerializedName("type") val type: PlaceType?,
    @SerializedName("admin_comment") val adminComment: String?,
    // ISO 8601, like "2026-12-23T18:30:00+00:00"
    @SerializedName("created_at") val createdAt: String
)

data class ContributionListResponse(
    @SerializedName("data") val data: List<Contribution>
)

val Contribution.actionLabel
    get() = when (action) {
        "create" -> "Lugar nuevo"
        "update" -> "Cambios"
        "delete" -> "Reporte"
        else -> "Contribución"
    }

val Contribution.statusLabel
    get() = when (status) {
        "approved" -> "Aprobado"
        "rejected" -> "Rechazado"
        else -> "En revisión"
    }

/**
 * "2026-12-23T18:30:00+00:00" as "Hoy", "Ayer", "Hace 3 días" or, after a week, "23 dic 2026",
 * counting days in the phone's time zone. Null if it can't be read.
 */
fun formatContributionDate(iso: String, now: Date = Date(), timeZone: TimeZone = TimeZone.getDefault()): String? {
    // SimpleDateFormat because java.time needs Android 8 and the app supports 7
    val date = try {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).parse(iso)
    } catch (e: ParseException) {
        null
    } ?: return null

    fun dayOf(d: Date) = Calendar.getInstance(timeZone).apply {
        time = d
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    // Noon to noon, so a day with a time change still counts as one
    val days = Math.round((dayOf(now) - dayOf(date)) / 86_400_000.0).toInt()

    return when (days) {
        0 -> "Hoy"
        1 -> "Ayer"
        in 2..6 -> "Hace $days días"
        else -> SimpleDateFormat("d MMM yyyy", Locale("es", "MX")).apply { this.timeZone = timeZone }.format(date).replace(".", "")
    }
}
