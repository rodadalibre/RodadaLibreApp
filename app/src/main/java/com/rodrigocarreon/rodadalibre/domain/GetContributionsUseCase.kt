package com.rodrigocarreon.rodadalibre.domain

import com.rodrigocarreon.rodadalibre.data.PlaceRepository
import com.rodrigocarreon.rodadalibre.data.model.Contribution
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class GetContributionsUseCase @Inject constructor(
    private val repository: PlaceRepository,
    private val refreshTokenUseCase: RefreshTokenUseCase
) {
    /** The user's contributions, newest first. Null without connection or session. */
    suspend operator fun invoke(): List<Contribution>? = try {
        refreshTokenUseCase.withFreshToken { repository.getContributions() }
            .takeIf { it.isSuccessful }?.body()?.data
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
