package com.michael.smoothmo

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.navDeepLink
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.michael.smoothmo.presentation.navigation.Screen
import com.michael.smoothmo.presentation.ui.*
import com.michael.smoothmo.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        // The foreground service can still run if declined; progress remains visible in-app.
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        
        val appContainer = (application as SmoothMoApp).container
        val factory = ViewModelFactory(appContainer)

        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val navController = rememberNavController()
                    
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Home.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(Screen.Home.route) {
                            val vm: HomeViewModel = viewModel(factory = factory)
                            HomeScreen(
                                onNavigateToPicker = { navController.navigate(Screen.Picker.route) },
                                onNavigateToProgress = { id -> navController.navigate(Screen.Progress.createRoute(id)) },
                                onNavigateToResult = { id -> navController.navigate(Screen.Result.createRoute(id)) },
                                viewModel = vm
                            )
                        }
                        
                        composable(Screen.Picker.route) {
                            VideoPickerScreen(
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToConfigure = { uri -> navController.navigate(Screen.Configure.createRoute(uri)) }
                            )
                        }
                        
                        composable(
                            route = Screen.Configure.route,
                            arguments = listOf(navArgument("videoUri") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val uri = backStackEntry.arguments?.getString("videoUri") ?: ""
                            val vm: ConfigureViewModel = viewModel(factory = factory)
                            ConfigureScreen(
                                videoUri = uri,
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToProgress = { id -> 
                                    navController.popBackStack(Screen.Home.route, false)
                                    navController.navigate(Screen.Progress.createRoute(id))
                                },
                                viewModel = vm
                            )
                        }
                        
                        composable(
                            route = Screen.Progress.route,
                            deepLinks = listOf(navDeepLink { uriPattern = "smoothmo://progress/{jobId}" })
                        ) { backStackEntry ->
                            val jobId = backStackEntry.arguments?.getString("jobId") ?: ""
                            val vm: ProgressViewModel = viewModel(factory = factory)
                            ProgressScreen(
                                jobId = jobId,
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToResult = { id ->
                                    navController.popBackStack(Screen.Home.route, false)
                                    navController.navigate(Screen.Result.createRoute(id))
                                },
                                viewModel = vm
                            )
                        }
                        
                        composable(Screen.Result.route) { backStackEntry ->
                            val jobId = backStackEntry.arguments?.getString("jobId") ?: ""
                            val vm: ResultViewModel = viewModel(factory = factory)
                            ResultScreen(
                                jobId = jobId,
                                onNavigateHome = { navController.popBackStack(Screen.Home.route, false) },
                                viewModel = vm
                            )
                        }
                    }
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        val isPermissionGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

        if (shouldRequestNotificationPermission(isPermissionGranted = isPermissionGranted)) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
