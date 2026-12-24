package com.rodrigocarreon.rodadalibre.data.network

import com.rodrigocarreon.rodadalibre.data.model.ContributionListResponse
import com.rodrigocarreon.rodadalibre.data.model.CreatePlaceRequest
import com.rodrigocarreon.rodadalibre.data.model.PhotoUploadResponse
import com.rodrigocarreon.rodadalibre.data.model.PlaceListResponse
import com.rodrigocarreon.rodadalibre.data.model.PlaceResponse
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface PlaceClient {
    @GET("v1/places")
    suspend fun getAllPlaces(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double
    ): Response<PlaceListResponse>

    @GET("v1/places/{id}")
    suspend fun getPlace(@Path("id") id: Int): Response<PlaceResponse>

    /** 201 when it is published right away (admins and moderators), 202 when it waits for review. */
    @POST("v1/places")
    suspend fun createPlace(@Body request: CreatePlaceRequest): Response<Unit>

    /** 200 when it is applied right away (admins and moderators), 202 when it waits for review. */
    @PUT("v1/places/{id}")
    suspend fun updatePlace(@Path("id") id: Int, @Body request: CreatePlaceRequest): Response<Unit>

    @GET("v1/contributions")
    suspend fun getContributions(): Response<ContributionListResponse>

    @Multipart
    @POST("v1/photos/upload")
    suspend fun uploadPhoto(@Part image: MultipartBody.Part): Response<PhotoUploadResponse>
}