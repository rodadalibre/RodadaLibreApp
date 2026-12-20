package com.rodrigocarreon.rodadalibre.data.model

import com.google.gson.annotations.SerializedName

data class CreatePlaceRequest(
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String?,
    @SerializedName("schedule") val schedule: String?,
    @SerializedName("capacity") val capacity: Int?,
    @SerializedName("cost") val cost: Double?,
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double,
    @SerializedName("photo_ids") val photoIds: List<Int> = emptyList(),
    // Only when editing: photos of the place to take out
    @SerializedName("remove_photo_ids") val removePhotoIds: List<Int>? = null
)

// shortcut: ids follow the order of the backend's PlacesSeeder, replace them when the API accepts the type or lists its categories
val PlaceType.categoryId: Int?
    get() = when (this) {
        PlaceType.STATION -> 1
        PlaceType.WORKSHOP -> 2
        PlaceType.STORE -> 3
        PlaceType.RESTROOM -> 4
        PlaceType.UNKNOWN -> null
    }
