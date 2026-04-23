package com.sinxn.expensetracker.core.util

import android.content.Context
import android.graphics.Bitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageStorageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val receiptsDir: File
        get() = context.getDir("receipts", Context.MODE_PRIVATE)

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
     * Deletes an image file from disk.
     */
    fun deleteImage(path: String) {
        val file = File(path)
        if (file.exists()) {
            file.delete()
        }
    }

    /**
     * Batch deletes all image files for a given list of paths.
     */
    fun deleteAllImages(imagePaths: List<String>) {
        imagePaths.forEach { deleteImage(it) }
    }
}
