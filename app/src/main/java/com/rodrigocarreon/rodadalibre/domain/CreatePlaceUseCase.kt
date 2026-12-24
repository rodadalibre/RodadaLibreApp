package com.rodrigocarreon.rodadalibre.domain

import com.rodrigocarreon.rodadalibre.core.PhotoCompressor
import com.rodrigocarreon.rodadalibre.data.PlaceRepository
import com.rodrigocarreon.rodadalibre.data.model.CreatePlaceRequest
import com.rodrigocarreon.rodadalibre.data.model.CreatePlaceResult
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class CreatePlaceUseCase @Inject constructor(
    private val repository: PlaceRepository,
    private val refreshTokenUseCase: RefreshTokenUseCase,
    private val photoCompressor: PhotoCompressor
) {
    /**
     * Uploads [photos] and then sends the place, or its changes when [placeId] is given. Each uploaded
     * photo's id is added to [uploadedIds], so calling it again after an error doesn't upload the same photo twice.
     */
    suspend operator fun invoke(
        request: CreatePlaceRequest,
        photos: List<String>,
        uploadedIds: MutableMap<String, Int>,
        placeId: Int? = null
    ): CreatePlaceResult {
        try {
            for (photo in photos) {
                if (photo in uploadedIds) continue
                val bytes = photoCompressor.compress(photo) ?: return CreatePlaceResult.PHOTO_ERROR
                val response = refreshTokenUseCase.withFreshToken { repository.uploadPhoto(bytes) }
                if (response.code() == 401) return CreatePlaceResult.SESSION_EXPIRED
                uploadedIds[photo] = response.body()?.photos?.firstOrNull()?.id
                    ?: return CreatePlaceResult.PHOTO_ERROR
            }

            val withPhotos = request.copy(photoIds = photos.mapNotNull { uploadedIds[it] })
            val response = refreshTokenUseCase.withFreshToken {
                if (placeId == null) repository.createPlace(withPhotos) else repository.updatePlace(placeId, withPhotos)
            }
            return when (response.code()) {
                200, 201 -> CreatePlaceResult.PUBLISHED
                202 -> CreatePlaceResult.PENDING
                401 -> CreatePlaceResult.SESSION_EXPIRED
                403 -> CreatePlaceResult.FORBIDDEN
                else -> CreatePlaceResult.ERROR
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return CreatePlaceResult.ERROR
        }
    }
}
