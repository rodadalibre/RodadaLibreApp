package com.rodrigocarreon.rodadalibre.domain

import com.rodrigocarreon.rodadalibre.data.PlaceRepository
import com.rodrigocarreon.rodadalibre.data.model.PlaceModel
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class GetPlaceUseCase @Inject constructor(
    private val repository: PlaceRepository
) {
    /** Fresh from the API, with the ids of its photos. Null without connection or when the place is gone. */
    suspend operator fun invoke(id: Int): PlaceModel? = try {
        repository.getPlace(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
