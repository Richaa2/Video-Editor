package com.richaa2.videoeditor.data.repository

import android.net.Uri
import com.richaa2.videoeditor.data.source.FFmpegVideoProcessor
import com.richaa2.videoeditor.data.source.FileStorageManager
import com.richaa2.videoeditor.data.source.VideoFileHelper
import com.richaa2.videoeditor.domain.model.EditOperation
import com.richaa2.videoeditor.domain.model.Video
import com.richaa2.videoeditor.domain.repository.VideoRepository
import kotlinx.coroutines.flow.Flow

class VideoRepositoryImpl(
    private val ffmpegProcessor: FFmpegVideoProcessor,
    private val fileStorageManager: FileStorageManager,
    private val videoFileHelper: VideoFileHelper
) : VideoRepository {

    override suspend fun getVideoInfo(uri: Uri): Result<Video> {
        return videoFileHelper.getVideoInfo(uri)
    }

    override suspend fun importVideo(uri: Uri): Result<Video> {
        return try {
            val originalVideoResult = videoFileHelper.getVideoInfo(uri)
            if (originalVideoResult.isFailure) {
                return originalVideoResult
            }

            val originalVideo = originalVideoResult.getOrNull()!!

            val copyResult = fileStorageManager.copyVideoToInternalStorage(
                uri = uri,
                originalFileName = originalVideo.name
            )

            if (copyResult.isFailure) {
                return Result.failure(copyResult.exceptionOrNull()!!)
            }

            val internalFile = copyResult.getOrNull()!!

            videoFileHelper.getVideoInfoFromPath(internalFile.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getVideoInfoFromPath(filePath: String): Result<Video> {
        return videoFileHelper.getVideoInfoFromPath(filePath)
    }

    override fun processVideo(
        video: Video,
        operations: List<EditOperation>,
        outputPath: String
    ): Flow<Result<Float>> {
        return ffmpegProcessor.processVideo(video, operations, outputPath)
    }

    override suspend fun cancelProcessing() {
        ffmpegProcessor.cancelProcessing()
    }
}
