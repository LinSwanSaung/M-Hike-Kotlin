package com.comp1786.mhike.ui.navigation

import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.navArgument

sealed class Screen(
    val route: String,
    val arguments: List<NamedNavArgument> = emptyList()
) {
    object Main : Screen("main")

    object AddHike : Screen("add_hike")

    object EditHike : Screen(
        route = "edit_hike/{hikeId}",
        arguments = listOf(
            navArgument("hikeId") { type = NavType.StringType }
        )
    ) {
        fun createRoute(hikeId: String) = "edit_hike/$hikeId"
    }

    object HikeDetail : Screen(
        route = "hike_detail/{hikeId}",
        arguments = listOf(
            navArgument("hikeId") { type = NavType.StringType }
        )
    ) {
        fun createRoute(hikeId: String) = "hike_detail/$hikeId"
    }

    object UiShowcase : Screen("ui_showcase")

    object AddObservation : Screen(
        route = "add_observation/{hikeId}",
        arguments = listOf(
            navArgument("hikeId") { type = NavType.StringType }
        )
    ) {
        fun createRoute(hikeId: String) = "add_observation/$hikeId"
    }

    object EditObservation : Screen(
        route = "edit_observation/{hikeId}/{observationId}",
        arguments = listOf(
            navArgument("hikeId") { type = NavType.StringType },
            navArgument("observationId") { type = NavType.StringType }
        )
    ) {
        fun createRoute(hikeId: String, observationId: String) = "edit_observation/$hikeId/$observationId"
    }

    object MapPicker : Screen("map_picker")

    object Navigation : Screen(
        route = "navigation/{destLat}/{destLng}",
        arguments = listOf(
            navArgument("destLat") { type = NavType.FloatType },
            navArgument("destLng") { type = NavType.FloatType }
        )
    ) {
        fun createRoute(destLat: Double, destLng: Double) = "navigation/$destLat/$destLng"
    }

}
