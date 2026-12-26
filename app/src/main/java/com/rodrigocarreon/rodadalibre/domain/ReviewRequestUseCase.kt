package com.rodrigocarreon.rodadalibre.domain

import com.rodrigocarreon.rodadalibre.data.PlaceRepository
import com.rodrigocarreon.rodadalibre.data.model.ReviewResult
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class ReviewRequestUseCase @Inject constructor(
    private val repository: PlaceRepository,
    private val refreshTokenUseCase: RefreshTokenUseCase
) {
    /** Approves the request, which applies it, or rejects it with an optional [comment] for its author. */
    suspend operator fun invoke(id: Int, approve: Boolean, comment: String? = null): ReviewResult = try {
        val response = refreshTokenUseCase.withFreshToken {
            if (approve) repository.approveRequest(id) else repository.rejectRequest(id, comment?.trim()?.ifEmpty { null })
        }
        when (response.code()) {
            200 -> ReviewResult.DONE
            // 400: processed already; 404: gone, like a request of a place deleted meanwhile
            400, 404 -> ReviewResult.ALREADY_REVIEWED
            else -> ReviewResult.ERROR
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ReviewResult.ERROR
    }
}
