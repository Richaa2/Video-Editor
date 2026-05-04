package com.richaa2.videoeditor

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.richaa2.videoeditor.domain.model.Video
import com.richaa2.videoeditor.presentation.editor.VideoEditorScreen
import com.richaa2.videoeditor.presentation.videogallery.VideoGalleryScreen
import com.richaa2.videoeditor.ui.theme.VideoEditorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VideoEditorTheme {
                VideoEditorApp()
            }
        }
    }
}

@Composable
fun VideoEditorApp() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.VideoGallery.route,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(Screen.VideoGallery.route) {
            VideoGalleryScreen(
                onNavigateToPlayer = { video ->
                    navController.navigate(
                        Screen.VideoEditor.createRoute(
                            videoUri = video.uri.toString(),
                            videoName = video.name,
                            duration = video.duration,
                            width = video.width,
                            height = video.height,
                            size = video.size
                        )
                    )
                }
            )
        }

        composable(
            route = Screen.VideoEditor.route,
            arguments = listOf(
                navArgument("videoUri") { type = NavType.StringType },
                navArgument("videoName") { type = NavType.StringType },
                navArgument("duration") { type = NavType.LongType },
                navArgument("width") { type = NavType.IntType },
                navArgument("height") { type = NavType.IntType },
                navArgument("size") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val videoUri = Uri.parse(backStackEntry.arguments?.getString("videoUri") ?: "")
            val videoName = backStackEntry.arguments?.getString("videoName") ?: ""
            val duration = backStackEntry.arguments?.getLong("duration") ?: 0L
            val width = backStackEntry.arguments?.getInt("width") ?: 0
            val height = backStackEntry.arguments?.getInt("height") ?: 0
            val size = backStackEntry.arguments?.getLong("size") ?: 0L

            val video = Video(
                uri = videoUri,
                name = videoName,
                duration = duration,
                width = width,
                height = height,
                size = size
            )

            VideoEditorScreen(
                video = video,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}

sealed class Screen(val route: String) {
    data object VideoGallery : Screen("video_gallery")

    data object VideoEditor : Screen(
        "video_editor/{videoUri}/{videoName}/{duration}/{width}/{height}/{size}"
    ) {
        fun createRoute(
            videoUri: String,
            videoName: String,
            duration: Long,
            width: Int,
            height: Int,
            size: Long
        ): String {
            return "video_editor/${Uri.encode(videoUri)}/$videoName/$duration/$width/$height/$size"
        }
    }
}