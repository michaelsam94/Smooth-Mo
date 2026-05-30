package com.michael.smoothmo.data.repository

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.michael.smoothmo.data.media.MetadataExtractor
import com.michael.smoothmo.domain.model.VideoMetadata
import com.michael.smoothmo.domain.repository.MediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

class MediaRepositoryImpl(
    private val context: Context,
    private val metadataExtractor: MetadataExtractor
) : MediaRepository {

    override suspend fun getVideoMetadata(uri: String): Result<VideoMetadata> {
        return metadataExtractor.getMetadata(uri)
    }

    override suspend fun exportToGallery(videoPath: String, displayName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(videoPath)
            if (!file.exists()) throw Exception("File does not exist")

            val contentValues = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/SmoothMo")
                }
            }

            val contentResolver = context.contentResolver
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }

            val uri = contentResolver.insert(collection, contentValues) ?: throw Exception("Failed to insert MediaStore entry")
            contentResolver.openOutputStream(uri)?.use { output ->
                FileInputStream(file).use { input ->
                    input.copyTo(output)
                }
            } ?: throw Exception("Failed to open output stream")

            uri.toString()
        }
    }
}
