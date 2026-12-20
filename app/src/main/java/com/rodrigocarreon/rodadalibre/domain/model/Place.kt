package com.rodrigocarreon.rodadalibre.domain.model

import com.rodrigocarreon.rodadalibre.data.database.entities.PlaceEntity
import com.rodrigocarreon.rodadalibre.data.model.PlaceType

data class Place (
    val id: Int,
    val type: PlaceType,
    val name: String,
    val description: String?,
    val schedule: String?,
    val cost: Double?,
    val capacity: Int?,
    val latitude: Double,
    val longitude: Double,
    val photos: List<String> = emptyList(),
    // Who created it: only they or an admin can edit it
    val userId: Int? = null
)

fun PlaceEntity.toDomain() =
    Place(id, type, name, description, schedule,cost, capacity, latitude, longitude, photos, userId)