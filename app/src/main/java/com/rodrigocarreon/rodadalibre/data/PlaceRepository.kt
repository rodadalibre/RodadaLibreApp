package com.rodrigocarreon.rodadalibre.data

import android.location.Location
import com.rodrigocarreon.rodadalibre.core.LocationProvider
import com.rodrigocarreon.rodadalibre.data.database.dao.PlaceDao
import com.rodrigocarreon.rodadalibre.data.database.entities.PlaceEntity
import com.rodrigocarreon.rodadalibre.data.model.ContributionListResponse
import com.rodrigocarreon.rodadalibre.data.model.CreatePlaceRequest
import com.rodrigocarreon.rodadalibre.data.model.ModerationRequestListResponse
import com.rodrigocarreon.rodadalibre.data.model.RejectRequestBody
import com.rodrigocarreon.rodadalibre.data.model.PhotoUploadResponse
import com.rodrigocarreon.rodadalibre.data.model.PlaceModel
import com.rodrigocarreon.rodadalibre.data.network.PlaceService
import com.rodrigocarreon.rodadalibre.domain.model.Place
import com.rodrigocarreon.rodadalibre.domain.model.toDomain
import retrofit2.Response
import javax.inject.Inject

class PlaceRepository @Inject constructor(
    private val service: PlaceService,
    private val placeDao: PlaceDao
) {
    suspend fun getAllPlacesFromApi(lat: Double, lng: Double): List<PlaceModel>{
        return service.getPlaces(lat, lng)
    }

    suspend fun getPlace(id: Int): PlaceModel? = service.getPlace(id)

    suspend fun createPlace(request: CreatePlaceRequest): Response<Unit> = service.createPlace(request)

    suspend fun getContributions(): Response<ContributionListResponse> = service.getContributions()

    suspend fun getModerationRequests(reviewed: Boolean): Response<ModerationRequestListResponse> = service.getModerationRequests(reviewed)

    suspend fun approveRequest(id: Int): Response<Unit> = service.approveRequest(id)

    suspend fun rejectRequest(id: Int, comment: String?): Response<Unit> = service.rejectRequest(id, comment)

    suspend fun updatePlace(id: Int, request: CreatePlaceRequest): Response<Unit> = service.updatePlace(id, request)

    suspend fun uploadPhoto(jpeg: ByteArray): Response<PhotoUploadResponse> = service.uploadPhoto(jpeg)

    /** Cached places within the sync radius of (lat, lng); other cities stay stored but hidden. */
    suspend fun getPlacesNear(lat: Double, lng: Double): List<Place>{
        return entitiesNear(lat, lng).map{ it.toDomain() }
    }

    // shortcut: filters every cached row in memory, move to a SQL bounding box if the cache grows to thousands
    private suspend fun entitiesNear(lat: Double, lng: Double): List<PlaceEntity>{
        val distance = FloatArray(1)
        return placeDao.getAllPlaces().filter {
            Location.distanceBetween(lat, lng, it.latitude, it.longitude, distance)
            distance[0] <= LocationProvider.SYNC_RADIUS_METERS
        }
    }

    /**
     * Offline-first sync of one area: upserts what the API returned and removes only the local
     * places inside the synced radius that the API no longer has. Other cities stay cached.
     */
    suspend fun syncArea(lat: Double, lng: Double, places: List<PlaceEntity>){
        // Insert before deleting so an interruption never loses cached places
        placeDao.insertAll(places)

        val freshIds = places.map { it.id }.toSet()
        val staleIds = entitiesNear(lat, lng).map { it.id }.filter { it !in freshIds }

        if (staleIds.isNotEmpty()) placeDao.deleteByIds(staleIds)
    }
}