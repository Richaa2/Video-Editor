package com.richaa2.videoeditor.di

import com.richaa2.videoeditor.data.repository.VideoRepositoryImpl
import com.richaa2.videoeditor.data.source.FFmpegVideoProcessor
import com.richaa2.videoeditor.data.source.FileStorageManager
import com.richaa2.videoeditor.data.source.VideoFileHelper
import com.richaa2.videoeditor.domain.repository.VideoRepository
import com.richaa2.videoeditor.presentation.editor.VideoEditorViewModel
import com.richaa2.videoeditor.presentation.videogallery.VideoGalleryViewModel
import com.richaa2.videoeditor.presentation.videoplayer.ExoPlayerManager
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {

    single {
        FFmpegVideoProcessor()
    }

    single {
        FileStorageManager(androidContext())
    }

    single {
        VideoFileHelper(androidContext())
    }

    single {
        ExoPlayerManager(androidContext())
    }

    single<VideoRepository> {
        VideoRepositoryImpl(
            ffmpegProcessor = get(),
            fileStorageManager = get(),
            videoFileHelper = get()
        )
    }

    viewModel {
        VideoGalleryViewModel(videoRepository = get())
    }



    viewModel {
        VideoEditorViewModel(
            exoPlayerManager = get(),
            videoRepository = get(),
            fileStorageManager = get()
        )
    }
}

val koinModules = listOf(appModule)
