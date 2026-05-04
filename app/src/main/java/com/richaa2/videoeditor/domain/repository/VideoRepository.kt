package com.richaa2.videoeditor.domain.repository

import android.net.Uri
import com.richaa2.videoeditor.domain.model.EditOperation
import com.richaa2.videoeditor.domain.model.Video
import kotlinx.coroutines.flow.Flow


interface VideoRepository {

    suspend fun getVideoInfo(uri: Uri): Result<Video>

    suspend fun importVideo(uri: Uri): Result<Video>

    suspend fun getVideoInfoFromPath(filePath: String): Result<Video>

    fun processVideo(
        video: Video,
        operations: List<EditOperation>,
        outputPath: String
    ): Flow<Result<Float>>

    suspend fun cancelProcessing()
}
