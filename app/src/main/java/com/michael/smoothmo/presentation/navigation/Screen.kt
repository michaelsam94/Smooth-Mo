package com.michael.smoothmo.presentation.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Picker : Screen("picker")
    object Configure : Screen("configure?videoUri={videoUri}") {
        fun createRoute(videoUri: String): String = "configure?videoUri=$videoUri"
    }
    object Progress : Screen("progress/{jobId}") {
        fun createRoute(jobId: String): String = "progress/$jobId"
    }
    object Result : Screen("result/{jobId}") {
        fun createRoute(jobId: String): String = "result/$jobId"
    }
}
