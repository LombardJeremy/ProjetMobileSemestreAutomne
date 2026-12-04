package com.grman.geofencing.nav

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.grman.geofencing.screens.auth.LoginScreen
import com.grman.geofencing.screens.auth.SignUpScreen
import com.grman.geofencing.screens.auth.WelcomeScreen
import com.grman.geofencing.screens.map.MapScreen
import com.grman.geofencing.screens.profile.ProfileScreen
import com.grman.geofencing.screens.zone.CreateZoneScreen
import com.grman.geofencing.screens.zone.ZoneDetailsScreen
import com.grman.geofencing.nav.zoneDetails

@Composable
fun AppNavHost(
    navController: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {

        composable(Routes.WELCOME) {
            WelcomeScreen(
                onSignUpClick = { navController.navigate(Routes.SIGN_UP) },
                onLogInClick = { navController.navigate(Routes.LOGIN) }
            )
        }

        composable(Routes.SIGN_UP) {
            SignUpScreen(
                onBackClick = { navController.popBackStack() },
                onLogInClick = { navController.navigate(Routes.LOGIN) { popUpTo(Routes.WELCOME) } },
                onSignUpSuccess = { navController.navigateToMainGraph() }
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                onBackClick = { navController.popBackStack() },
                onSignUpClick = { navController.navigate(Routes.SIGN_UP) { popUpTo(Routes.WELCOME) } },
                onLoginSuccess = { navController.navigateToMainGraph() }
            )
        }

        composable(Routes.MAP) {
            MapScreen(
                onCreateZoneClick = { lat, lng -> navController.navigate(Routes.createZone(lat, lng)) },
                onZoneClick = { id -> navController.navigate(zoneDetails(id)) }
            )
        }

        composable(Routes.PROFILE) {
            ProfileScreen()
        }

        composable(
            route = Routes.CREATE_ZONE_PATTERN,
            arguments = listOf(
                navArgument(Routes.ARG_LAT) { type = NavType.StringType },
                navArgument(Routes.ARG_LNG) { type = NavType.StringType }
            )
        ) { entry ->
            val lat = entry.arguments?.getString(Routes.ARG_LAT)?.toDoubleOrNull() ?: 0.0
            val lng = entry.arguments?.getString(Routes.ARG_LNG)?.toDoubleOrNull() ?: 0.0

            CreateZoneScreen(
                lat = lat,
                lng = lng,
                onBackClick = { navController.popBackStack() },
                onModifyLocationClick = { navController.popBackStack() },
                onPublishSuccess = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.ZONE_DETAILS,
            arguments = listOf(navArgument("zoneId") { type = NavType.StringType })
        ) { entry ->
            ZoneDetailsScreen(
                zoneId = entry.arguments?.getString("zoneId").orEmpty(),
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

// Après connexion : va sur la carte et retire tout l'historique d'auth (retour pas possible)
fun NavHostController.navigateToMainGraph() {
    navigate(Routes.MAP) {
        popUpTo(Routes.WELCOME) { inclusive = true }
        launchSingleTop = true
    }
}