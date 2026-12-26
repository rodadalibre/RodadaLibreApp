package com.rodrigocarreon.rodadalibre.domain

import com.rodrigocarreon.rodadalibre.data.PlaceRepository
import com.rodrigocarreon.rodadalibre.data.model.ModerationRequest
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class GetModerationRequestsUseCase @Inject constructor(
    private val repository: PlaceRepository,
    private val refreshTokenUseCase: RefreshTokenUseCase
) {
    /**
     * The requests waiting for review, oldest first, or with [reviewed] the latest approved and rejected.
     * Null without connection or permission.
     */
    suspend operator fun invoke(reviewed: Boolean = false): List<ModerationRequest>? = try {
        refreshTokenUseCase.withFreshToken { repository.getModerationRequests(reviewed) }
            .takeIf { it.isSuccessful }?.body()?.data
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
