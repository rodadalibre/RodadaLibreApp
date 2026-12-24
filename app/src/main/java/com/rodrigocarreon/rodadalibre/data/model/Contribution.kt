package com.rodrigocarreon.rodadalibre.data.model

import com.google.gson.annotations.SerializedName
import java.text.ParseException
import java.text.SimpleDateFormat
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
        "approved" -> "Aprobada"
        "rejected" -> "Rechazada"
        else -> "En revisión"
    }

/** "2026-12-23T18:30:00+00:00" as "23 dic 2026", in the phone's time zone. Null if it can't be read. */
fun formatContributionDate(iso: String, timeZone: TimeZone = TimeZone.getDefault()): String? = try {
    // SimpleDateFormat because java.time needs Android 8 and the app supports 7
    val date = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).parse(iso) ?: return null
    SimpleDateFormat("d MMM yyyy", Locale("es", "MX")).apply { this.timeZone = timeZone }.format(date).replace(".", "")
} catch (e: ParseException) {
    null
}
