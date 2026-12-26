package com.rodrigocarreon.rodadalibre.data.network

import com.rodrigocarreon.rodadalibre.data.model.ContributionListResponse
import com.rodrigocarreon.rodadalibre.data.model.CreatePlaceRequest
import com.rodrigocarreon.rodadalibre.data.model.ModerationRequestListResponse
import com.rodrigocarreon.rodadalibre.data.model.RejectRequestBody
import com.rodrigocarreon.rodadalibre.data.model.PhotoUploadResponse
import com.rodrigocarreon.rodadalibre.data.model.PlaceModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import retrofit2.Response
import javax.inject.Inject

class PlaceService @Inject constructor(
    private val api: PlaceClient
){
    suspend fun getPlaces(lat: Double, lng: Double): List<PlaceModel>{
        return withContext(Dispatchers.IO){
            val response = api.getAllPlaces(lat, lng)
            // Throw so a server error is not mistaken for "no places nearby" and wipe the local DB
            if (!response.isSuccessful) throw HttpException(response)
            response.body()?.data ?: emptyList()
        }
    }

    /** Null when the place doesn't exist anymore or the server fails. */
    suspend fun getPlace(id: Int): PlaceModel? = withContext(Dispatchers.IO) {
        api.getPlace(id).takeIf { it.isSuccessful }?.body()?.data
    }

    suspend fun createPlace(request: CreatePlaceRequest): Response<Unit> = api.createPlace(request)

    suspend fun getContributions(): Response<ContributionListResponse> = api.getContributions()

    suspend fun getModerationRequests(reviewed: Boolean): Response<ModerationRequestListResponse> =
        api.getModerationRequests(if (reviewed) "reviewed" else null)

    suspend fun approveRequest(id: Int): Response<Unit> = api.approveRequest(id)

    suspend fun rejectRequest(id: Int, comment: String?): Response<Unit> = api.rejectRequest(id, RejectRequestBody(comment))

    suspend fun updatePlace(id: Int, request: CreatePlaceRequest): Response<Unit> = api.updatePlace(id, request)

    suspend fun uploadPhoto(jpeg: ByteArray): Response<PhotoUploadResponse> =
        api.uploadPhoto(
            MultipartBody.Part.createFormData("images[]", "photo.jpg", jpeg.toRequestBody("image/jpeg".toMediaType()))
        )
}