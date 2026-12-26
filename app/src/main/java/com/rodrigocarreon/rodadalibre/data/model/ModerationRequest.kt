package com.rodrigocarreon.rodadalibre.data.model

import com.google.android.gms.maps.model.LatLng
import com.google.gson.annotations.SerializedName
import com.rodrigocarreon.rodadalibre.domain.model.scheduleTo12Hour
import java.math.BigDecimal

/** A pending change to a place, as the moderators see it. */
data class ModerationRequest(
    @SerializedName("id") val id: Int,
    // "create", "update" or "delete"
    @SerializedName("action") val action: String,
    // "pending", "approved" or "rejected"
    @SerializedName("status") val status: String = "pending",
    // What the user sent: the place's fields, photo_ids, remove_photo_ids, or a report's reason and name
    @SerializedName("payload") val payload: Map<String, Any?>?,
    @SerializedName("user") val user: RequestAuthor,
    // The place as it is now, with the payload's keys; null for a new place
    @SerializedName("current") val current: Map<String, Any?>?,
    @SerializedName("photos_to_add") val photosToAdd: List<PhotoItem> = emptyList(),
    @SerializedName("photos_to_remove") val photosToRemove: List<PhotoItem> = emptyList(),
    @SerializedName("admin_comment") val adminComment: String? = null,
    // Who approved or rejected it: the API only sends it to admins
    @SerializedName("reviewer") val reviewer: RequestAuthor? = null,
    // "2026-12-23 18:30:00", in UTC
    @SerializedName("created_at") val createdAt: String
)

data class RequestAuthor(
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String
)

data class ModerationRequestListResponse(
    @SerializedName("data") val data: List<ModerationRequest>
)

data class RejectRequestBody(
    @SerializedName("admin_comment") val adminComment: String?
)

/** DONE: applied or rejected. ALREADY_REVIEWED: another moderator got there first. */
enum class ReviewResult { DONE, ALREADY_REVIEWED, ERROR }

/** One field of a request: what the place has now and what it would have. Null is empty. */
data class FieldChange(val label: String, val before: String?, val after: String?)

val ModerationRequest.placeName: String?
    get() = (payload?.get("name") ?: current?.get("name")) as? String

val ModerationRequest.placeType: PlaceType?
    get() = categoryType(payload?.get("category_id") ?: current?.get("category_id"))

/** "Carlos M.": short enough for a card. */
val RequestAuthor.shortName: String
    get() = listOfNotNull(firstName, lastName.firstOrNull()?.let { "$it." }).joinToString(" ")

val ModerationRequest.authorName: String get() = user.shortName

private fun latLng(fields: Map<String, Any?>?): LatLng? {
    val lat = number(fields?.get("latitude"))?.toDouble() ?: return null
    val lng = number(fields?.get("longitude"))?.toDouble() ?: return null
    return LatLng(lat, lng)
}

/** Where the place would be: the proposed point, or where it is for a report. */
val ModerationRequest.location: LatLng? get() = latLng(payload).takeIf { action != "delete" } ?: latLng(current)

/** Where an edited place is now, only when the edit moves it. */
val ModerationRequest.previousLocation: LatLng?
    get() = latLng(current).takeIf { action == "update" && it != null && location(current) != location(payload) }

val ModerationRequest.reason: String? get() = (payload?.get("reason") as? String)?.takeIf { it.isNotBlank() }

/** The date in the ISO form [formatContributionDate] reads. */
val ModerationRequest.createdAtIso: String get() = createdAt.replace(' ', 'T') + "+00:00"

val ModerationRequest.actionLabel
    get() = when (action) {
        "create" -> "Lugar nuevo"
        "update" -> "Cambios"
        "delete" -> "Reporte"
        else -> "Solicitud"
    }

private fun categoryType(id: Any?): PlaceType? {
    val number = (id as? Number)?.toInt() ?: (id as? String)?.toIntOrNull() ?: return null
    return PlaceType.entries.firstOrNull { it.categoryId == number }
}

private fun number(value: Any?): BigDecimal? = when (value) {
    is Number -> BigDecimal(value.toString())
    // MySQL gives decimals as text, like "21.8800000"
    is String -> value.toBigDecimalOrNull()
    else -> null
}

private fun text(value: Any?) = (value as? String)?.trim()?.ifEmpty { null }

private fun location(fields: Map<String, Any?>?): String? {
    val lat = number(fields?.get("latitude")) ?: return null
    val lng = number(fields?.get("longitude")) ?: return null
    // About a meter, enough to tell whether the pin moved
    return "%.5f, %.5f".format(java.util.Locale.US, lat, lng)
}

/**
 * The fields of a request as before and after. For an edit, only the ones that change: a field the
 * request doesn't send stays as it is. [typeLabel] names a place type.
 */
fun requestChanges(request: ModerationRequest, typeLabel: (PlaceType) -> String): List<FieldChange> {
    // A report changes no field: it hides the place
    if (request.action == "delete") return emptyList()
    val payload = request.payload ?: return emptyList()
    val current = request.current
    val fields = listOf<Triple<String, String, (Any?) -> String?>>(
        Triple("category_id", "Tipo") { value -> categoryType(value)?.let(typeLabel) },
        Triple("name", "Nombre", ::text),
        Triple("description", "Descripción", ::text),
        Triple("schedule", "Horario") { value -> text(value)?.let(::scheduleTo12Hour) },
        Triple("capacity", "Capacidad") { value -> number(value)?.toInt()?.toString() },
        Triple("cost", "Costo") { value -> number(value)?.stripTrailingZeros()?.toPlainString()?.let { "$$it" } }
    )

    val changes = fields.filter { (key) -> key in payload }.map { (key, label, show) ->
        FieldChange(label, current?.let { show(it[key]) }, show(payload[key]))
    } + FieldChange("Ubicación", location(current), location(payload))

    return if (request.action == "update") changes.filter { it.before != it.after } else changes.filter { it.after != null }
}
