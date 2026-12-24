package com.rodrigocarreon.rodadalibre.data.model

import com.google.gson.annotations.SerializedName

data class User (
    @SerializedName("id") val id: Int,
    @SerializedName("first_name") val first_name: String,
    @SerializedName("last_name") val last_name: String,
    @SerializedName("email") val email: String,
    // "admin" or "moderator", whose changes skip the review; null for everyone else
    @SerializedName("role") val role: String? = null
)