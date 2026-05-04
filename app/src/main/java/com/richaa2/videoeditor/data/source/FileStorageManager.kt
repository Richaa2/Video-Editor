package com.richaa2.videoeditor.data.source

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID


class FileStorageManager(private val context: Context) {

    suspend fun copyVideoToInternalStorage(
        uri: Uri,
        originalFileName: String? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val extension = originalFileName?.substringAfterLast('.', "mp4") ?: "mp4"

            val fileName = "video_${UUID.randomUUID()}.$extension"

            val videosDir = File(context.filesDir, "videos").apply {
                if (!exists()) mkdirs()
            }

            val destinationFile = File(videosDir, fileName)

            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                FileOutputStream(destinationFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            } ?: return@withContext Result.failure(
                IOException("Unable to open input stream for URI: $uri")
            )

            Result.success(destinationFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun saveVideoToMediaStore(
        sourcePath: String,
        displayName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists()) {
                return@withContext Result.failure(IOException("Source file does not exist: $sourcePath"))
            }

            val extension = sourceFile.extension.ifEmpty { "mp4" }
            val mimeType = "video/$extension"

            val contentValues = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "$displayName.$extension")
                put(MediaStore.Video.Media.MIME_TYPE, mimeType)
                put(MediaStore.Video.Media.DATE_ADDED, System.currentTimeMillis() / 1000)
                put(MediaStore.Video.Media.DATE_MODIFIED, System.currentTimeMillis() / 1000)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/VideoEditor")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }

            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }

            val uri = context.contentResolver.insert(collection, contentValues)
                ?: return@withContext Result.failure(IOException("Failed to create MediaStore entry"))

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(sourceFile).use { inputStream ->
                    inputStream.copyTo(outputStream)
                }
            } ?: return@withContext Result.failure(IOException("Failed to open output stream"))

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Video.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, contentValues, null, null)
            }

            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
