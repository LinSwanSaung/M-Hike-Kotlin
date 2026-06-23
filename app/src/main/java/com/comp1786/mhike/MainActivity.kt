package com.comp1786.mhike

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.comp1786.mhike.ui.navigation.Screen
import com.comp1786.mhike.ui.screens.main.MainScreen
import com.comp1786.mhike.ui.screens.main.MainViewModel
import com.comp1786.mhike.ui.screens.main.MainViewModelFactory
import com.comp1786.mhike.ui.screens.addedit.AddEditHikeScreen
import com.comp1786.mhike.ui.screens.addedit.AddEditHikeViewModel
import com.comp1786.mhike.ui.screens.addedit.AddEditHikeViewModelFactory
import com.comp1786.mhike.ui.screens.detail.HikeDetailScreen
import com.comp1786.mhike.ui.screens.detail.HikeDetailViewModel
import com.comp1786.mhike.ui.screens.detail.HikeDetailViewModelFactory
import com.comp1786.mhike.ui.screens.observation.AddEditObservationScreen
import com.comp1786.mhike.ui.screens.observation.AddEditObservationViewModel
import com.comp1786.mhike.ui.screens.observation.AddEditObservationViewModelFactory
import com.comp1786.mhike.ui.screens.maps.MapPickerScreen
import com.comp1786.mhike.ui.screens.maps.MapPickerViewModel
import com.comp1786.mhike.ui.screens.maps.MapPickerViewModelFactory
import com.comp1786.mhike.ui.screens.navigation.NavigationScreen
import com.comp1786.mhike.ui.screens.navigation.NavigationViewModel
import com.comp1786.mhike.ui.screens.navigation.NavigationViewModelFactory
import com.comp1786.mhike.ui.theme.AppTheme
import androidx.compose.ui.platform.LocalContext
import com.comp1786.mhike.utils.SpotResultHolder

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val application = application as MHikeApplication

        setContent {
            // Create a state that tracks theme changes - use a shared state object
            val themeState = remember { 
                mutableStateOf(com.comp1786.mhike.utils.ThemePreferences.getThemeVersion(this))
            }
            
            // Observe theme version changes with polling
            LaunchedEffect(Unit) {
                while (true) {
                    kotlinx.coroutines.delay(50) // Check every 50ms for faster response
                    val currentVersion = com.comp1786.mhike.utils.ThemePreferences.getThemeVersion(this@MainActivity)
                    if (currentVersion != themeState.value) {
                        themeState.value = currentVersion
                    }
                }
            }
            
           
            val isSystemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val themeMode = remember(themeState.value) { 
                com.comp1786.mhike.utils.ThemePreferences.getThemeMode(this)
            }
            val shouldUseDark = remember(themeState.value, isSystemDark) {
                when (themeMode) {
                    com.comp1786.mhike.utils.ThemePreferences.ThemeMode.LIGHT -> false
                    com.comp1786.mhike.utils.ThemePreferences.ThemeMode.DARK -> true
                    com.comp1786.mhike.utils.ThemePreferences.ThemeMode.SYSTEM -> isSystemDark
                }
            }
            
            AppTheme(
                darkTheme = shouldUseDark,
                themeVersionKey = themeState.value
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MHikeApp(application = application)
                }
            }
        }
    }
}

@Composable
fun MHikeApp(
    application: MHikeApplication,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Main.route
    ) {
        composable(Screen.Main.route) {
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModelFactory(application.hikeRepository, application.spotRepository)
            )
            MainScreen(
                viewModel = viewModel,
                onNavigateToAddHike = {
                    navController.navigate(Screen.AddHike.route)
                },
                onNavigateToHikeDetail = { hikeId ->
                    navController.navigate(Screen.HikeDetail.createRoute(hikeId))
                }
            )
        }

        composable(Screen.AddHike.route) { backStackEntry ->
            // Scope ViewModel to the back stack entry to ensure it persists across navigation
            val viewModel: AddEditHikeViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                viewModelStoreOwner = backStackEntry,
                factory = AddEditHikeViewModelFactory(
                    application.hikeRepository,
                    application.spotRepository
                )
            )
            
            AddEditHikeScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToMapPicker = { onSpotSaved ->
                    println("M-Hike: AddHike - Storing callback in SpotResultHolder")
                    // Store the callback in SpotResultHolder before navigating
                    SpotResultHolder.setCallback(onSpotSaved)
                    navController.navigate(Screen.MapPicker.route)
                },
                viewModel = viewModel
            )
        }

        composable(
            route = Screen.EditHike.route,
            arguments = Screen.EditHike.arguments
        ) { backStackEntry ->
            val hikeId = backStackEntry.arguments?.getString("hikeId") ?: return@composable
            // Scope ViewModel to the back stack entry to ensure it persists across navigation
            val viewModel: AddEditHikeViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                viewModelStoreOwner = backStackEntry,
                factory = AddEditHikeViewModelFactory(
                    application.hikeRepository,
                    application.spotRepository,
                    hikeId
                )
            )
            
            AddEditHikeScreen(
                hikeId = hikeId,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToMapPicker = { onSpotSaved ->
                    println("M-Hike: EditHike - Storing callback in SpotResultHolder for hikeId: $hikeId")
                    // Store the callback in SpotResultHolder before navigating
                    SpotResultHolder.setCallback(onSpotSaved)
                    navController.navigate(Screen.MapPicker.route)
                },
                viewModel = viewModel
            )
        }

        composable(
            route = Screen.HikeDetail.route,
            arguments = Screen.HikeDetail.arguments
        ) { backStackEntry ->
            val hikeId = backStackEntry.arguments?.getString("hikeId") ?: return@composable
            val viewModel: HikeDetailViewModel = viewModel(
                factory = HikeDetailViewModelFactory(application, application.hikeRepository, application.spotRepository, hikeId)
            )
            HikeDetailScreen(
                hikeId = hikeId,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToEdit = { editHikeId ->
                    navController.navigate(Screen.EditHike.createRoute(editHikeId))
                },
                onNavigateToAddObservation = { hikeIdParam ->
                    navController.navigate(Screen.AddObservation.createRoute(hikeIdParam))
                },
                onNavigateToEditObservation = { hikeIdParam, observationId ->
                    navController.navigate(Screen.EditObservation.createRoute(hikeIdParam, observationId))
                },
                onNavigateToNavigation = { destLat, destLng, destName ->
                    navController.navigate(Screen.Navigation.createRoute(destLat, destLng))
                },
                viewModel = viewModel
            )
        }

        composable(
            route = Screen.AddObservation.route,
            arguments = Screen.AddObservation.arguments
        ) { backStackEntry ->
            val hikeId = backStackEntry.arguments?.getString("hikeId") ?: return@composable
            val viewModel: AddEditObservationViewModel = viewModel(
                factory = AddEditObservationViewModelFactory(application.hikeRepository, hikeId)
            )
            AddEditObservationScreen(
                hikeId = hikeId,
                onNavigateBack = {
                    navController.popBackStack()
                },
                viewModel = viewModel
            )
        }

        composable(
            route = Screen.EditObservation.route,
            arguments = Screen.EditObservation.arguments
        ) { backStackEntry ->
            val hikeId = backStackEntry.arguments?.getString("hikeId") ?: return@composable
            val observationId = backStackEntry.arguments?.getString("observationId") ?: return@composable
            val viewModel: AddEditObservationViewModel = viewModel(
                factory = AddEditObservationViewModelFactory(application.hikeRepository, hikeId, observationId)
            )
            AddEditObservationScreen(
                hikeId = hikeId,
                observationId = observationId,
                onNavigateBack = {
                    navController.popBackStack()
                },
                viewModel = viewModel
            )
        }

        composable(Screen.MapPicker.route) { backStackEntry ->
            val context = LocalContext.current
            val viewModel: MapPickerViewModel = viewModel(
                factory = MapPickerViewModelFactory(application.spotRepository, context)
            )
            
            MapPickerScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onSpotSaved = { lat, lng, name ->
                    // Invoke the callback stored in SpotResultHolder immediately
                    // This will update the ViewModel in the previous screen
                    SpotResultHolder.invokeCallback(lat, lng, name)
                },
                viewModel = viewModel
            )
        }

        composable(
            route = Screen.Navigation.route,
            arguments = Screen.Navigation.arguments
        ) { backStackEntry ->
            val destLat = backStackEntry.arguments?.getFloat("destLat")?.toDouble() ?: return@composable
            val destLng = backStackEntry.arguments?.getFloat("destLng")?.toDouble() ?: return@composable
            val viewModel: NavigationViewModel = viewModel(
                factory = NavigationViewModelFactory()
            )
            
            NavigationScreen(
                destinationLat = destLat,
                destinationLng = destLng,
                destinationName = null, // Could be passed as argument if needed
                onNavigateBack = {
                    navController.popBackStack()
                },
                viewModel = viewModel
            )
        }

    }
}
