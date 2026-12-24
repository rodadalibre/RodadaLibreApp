package com.rodrigocarreon.rodadalibre.domain

import com.rodrigocarreon.rodadalibre.data.AuthRepository
import retrofit2.Response
import javax.inject.Inject

class RefreshTokenUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): Boolean = repository.refreshToken()

    /** Runs [call] once more after refreshing the token, if it answered 401: the token lasts an hour. */
    suspend fun <T> withFreshToken(call: suspend () -> Response<T>): Response<T> {
        val response = call()
        return if (response.code() == 401 && invoke()) call() else response
    }
}