package com.sinxn.expensetracker.core.util

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageStorageManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val receiptsDir: File
        get() = context.getDir("receipts", Context.MODE_PRIVATE)

    private val cameraCacheDir: File
        get() = File(context.cacheDir, "receipt_camera").apply { mkdirs() }

    /**
     * Saves a bitmap image to internal storage.
     * @return The absolute path to the saved image file.
     */
    fun saveImage(bitmap: Bitmap, transactionId: Long): String {
        val filename = "IMG_txn_${transactionId}_${UUID.randomUUID()}.jpg"
        val file = File(receiptsDir, filename)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        return file.absolutePath
    }

    /**
     * Copies a picked or captured image into private receipt storage.
     * @return The absolute path to the saved image file.
     */
    fun saveImage(uri: Uri, transactionId: Long): String {
        val filename = "IMG_txn_${transactionId}_${UUID.randomUUID()}.jpg"
        val file = File(receiptsDir, filename)
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Unable to open image stream." }
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        }
        return file.absolutePath
    }

    /**
     * Creates a temporary content Uri that Android's camera app can write into.
     */
    fun createTemporaryCameraImageUri(): Uri {
        val file = File(cameraCacheDir, "camera_${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Deletes an image file from disk.
     */
    fun deleteImage(path: String) {
        val file = File(path)
        if (file.exists()) {
            file.delete()
        }
    }

    fun deleteTemporaryImage(uri: Uri) {
        context.contentResolver.delete(uri, null, null)
    }

    /**
     * Batch deletes all image files for a given list of paths.
     */
    fun deleteAllImages(imagePaths: List<String>) {
        imagePaths.forEach { deleteImage(it) }
    }
}
