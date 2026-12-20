package com.rodrigocarreon.rodadalibre.core

import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject

class PhotoCompressor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /**
     * The photo as a JPEG well under the backend's 5 MB limit, or null if it can't be read.
     * Re-encoding also drops the EXIF data, so the user's photos don't reveal where they were taken.
     */
    suspend fun compress(uri: String): ByteArray? {
        val request = ImageRequest.Builder(context)
            .data(uri)
            .size(MAX_SIDE_PX)
            // Never upscales a smaller photo
            .precision(Precision.INEXACT)
            .allowHardware(false)
            .build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return null

        return withContext(Dispatchers.Default) {
            ByteArrayOutputStream().also {
                result.drawable.toBitmap().compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it)
            }.toByteArray()
        }
    }

    private companion object {
        const val MAX_SIDE_PX = 1600
        const val JPEG_QUALITY = 80
    }
}
