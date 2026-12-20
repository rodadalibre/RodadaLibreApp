package com.rodrigocarreon.rodadalibre.core

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

/** Temporary files where the camera app leaves the photos taken for a contribution. */
class CameraPhotos @Inject constructor(
    @ApplicationContext private val context: Context
) {
    // Must match res/xml/file_paths.xml
    private val folder get() = File(context.cacheDir, "camera_photos")

    /** Throws an IOException if the file can't be created, for example with the storage full. */
    fun newPhotoUri(): Uri {
        folder.mkdirs()
        val file = File.createTempFile("photo", ".jpg", folder)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun deleteAll() {
        folder.deleteRecursively()
    }
}
