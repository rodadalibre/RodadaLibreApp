package com.rodrigocarreon.rodadalibre.data.model

import com.google.gson.annotations.SerializedName

data class PhotoUploadResponse(
    @SerializedName("photos") val photos: List<UploadedPhoto>
)

data class UploadedPhoto(
    @SerializedName("id") val id: Int
)
