package com.grman.geofencing.screens.map

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

private fun Context.isGranted(permission: String) = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

// Demande les permissions dans l'ordre : localisation -> notifications -> arrière-plan
// Retourne true quand la localisation précise est accordée
@Composable
fun rememberLocationPermission(): Boolean {
    val context = LocalContext.current
    var hasLocation by remember { mutableStateOf(context.isGranted(Manifest.permission.ACCESS_FINE_LOCATION)) }

    // Arrière-plan (si refusée, le geofencing ne marche que app ouverte)
    val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()
    ) {

    }

    fun requestBackground() {
        if (Build.VERSION.SDK_INT >= 29 && !context.isGranted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
            backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
    }

    // Notifications, puis on enchaîne sur l'arrière-plan
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()
    ) {
        requestBackground()
    }

    // Localisation
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasLocation = it[Manifest.permission.ACCESS_FINE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!hasLocation) {
            locationLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    // Dès que la localisation est accordée : notifications puis arrière-plan
    LaunchedEffect(hasLocation) {
        if (!hasLocation)
            return@LaunchedEffect

        // Notifications
        if (Build.VERSION.SDK_INT >= 33 && !context.isGranted(Manifest.permission.POST_NOTIFICATIONS)) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else { // Background
            requestBackground()
        }
    }

    return hasLocation
}