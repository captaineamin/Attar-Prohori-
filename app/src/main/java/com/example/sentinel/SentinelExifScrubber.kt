package com.example.sentinel

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ExifScrubResult(
    val cleanedFile: File,
    val removedTags: List<String>,
    val originalSizeBytes: Long,
    val cleanedSizeBytes: Long
)

/**
 * Module 4b — Zero-Permission Photo EXIF Metadata Remover.
 * Uses Android Photo Picker URIs (no storage permission), inspects GPS/camera/time EXIF tags,
 * and re-encodes raw pixel data into a clean metadata-free JPEG shared via FileProvider.
 */
object SentinelExifScrubber {

    suspend fun scrubPhotoExif(context: Context, uri: Uri): Result<ExifScrubResult> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val tempIn = File(context.cacheDir, "exif_tmp_${System.currentTimeMillis()}.jpg")
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempIn).use { output -> input.copyTo(output) }
            } ?: error("Unable to read selected image.")

            val originalSize = tempIn.length()
            val removed = detectExifTags(tempIn)

            val bitmap = BitmapFactory.decodeFile(tempIn.absolutePath)
                ?: error("Selected file is not a valid bitmap image.")

            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val outFile = File(reportsDir, "soldier_clean_${System.currentTimeMillis()}.jpg")
            try {
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
            } finally {
                bitmap.recycle()
                tempIn.delete()
            }

            ExifScrubResult(
                cleanedFile = outFile,
                removedTags = removed,
                originalSizeBytes = originalSize,
                cleanedSizeBytes = outFile.length()
            )
        }
    }

    fun shareCleanedPhoto(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Metadata-Free Photo"))
    }

    private fun detectExifTags(file: File): List<String> {
        val found = mutableListOf<String>()
        runCatching {
            val exif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ExifInterface(file)
            } else {
                ExifInterface(file.absolutePath)
            }
            if (!exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE).isNullOrBlank()) found.add("GPS Latitude")
            if (!exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE).isNullOrBlank()) found.add("GPS Longitude")
            if (!exif.getAttribute(ExifInterface.TAG_DATETIME).isNullOrBlank()) found.add("Capture Timestamp")
            if (!exif.getAttribute(ExifInterface.TAG_MAKE).isNullOrBlank()) found.add("Device Make")
            if (!exif.getAttribute(ExifInterface.TAG_MODEL).isNullOrBlank()) found.add("Device Model")
            if (!exif.getAttribute(ExifInterface.TAG_SOFTWARE).isNullOrBlank()) found.add("Software Tag")
            if (!exif.getAttribute(ExifInterface.TAG_SUBSEC_TIME).isNullOrBlank()) found.add("Sub-second Time")
        }
        return found
    }
}
