package com.pupspc.mapalubak

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.pupspc.mapalubak.components.BottomNavBar
import com.pupspc.mapalubak.data.FirestoreManager
import com.pupspc.mapalubak.data.model.RideRecord
import com.pupspc.mapalubak.data.model.RoutePoint
import com.pupspc.mapalubak.screens.HomeScreen
import com.pupspc.mapalubak.screens.LoginScreen
import com.pupspc.mapalubak.screens.MapScreen
import com.pupspc.mapalubak.screens.ProfileScreen
import com.pupspc.mapalubak.screens.ReportScreen
import com.pupspc.mapalubak.screens.SignUpScreen
import com.pupspc.mapalubak.service.RideTrackingService
import com.pupspc.mapalubak.state.RideStateManager
import com.pupspc.mapalubak.ui.navigation.Screen
import com.pupspc.mapalubak.ui.theme.BaseBackground
import com.pupspc.mapalubak.ui.theme.MapaLubakTheme
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("mapalubak_prefs", Context.MODE_PRIVATE) }

            // Persisted dark mode state across app restarts
            var isDarkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", false)) }

            MapaLubakTheme(darkTheme = isDarkMode) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val isRideActive by RideStateManager.isRideActive.collectAsStateWithLifecycle()
                val currentLocation by RideStateManager.currentLocation.collectAsStateWithLifecycle()
                val severePotholes by RideStateManager.severePotholes.collectAsStateWithLifecycle()
                val notificationsEnabled by RideStateManager.notificationsEnabled.collectAsStateWithLifecycle()

                // Sync persisted notification preference on launch and after login
                LaunchedEffect(Unit) {
                    RideStateManager.setNotificationsEnabled(prefs.getBoolean("notifications_enabled", true))
                }
                LaunchedEffect(currentRoute) {
                    val uid = FirebaseAuth.getInstance().currentUser?.uid
                    if (uid != null && currentRoute != Screen.Login.route && currentRoute != Screen.SignUp.route) {
                        val userRecord = FirestoreManager.getUser(uid)
                        if (userRecord != null) {
                            RideStateManager.setNotificationsEnabled(userRecord.notificationsEnabled)
                            prefs.edit().putBoolean("notifications_enabled", userRecord.notificationsEnabled).apply()
                        }
                    }
                }

                var hasLocationPermission by remember {
                    mutableStateOf(
                        (ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED ||
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED) &&
                                (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED)
                    )
                }

                val settingResultRequest = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult()
                ) { activityResult ->
                    if (activityResult.resultCode == android.app.Activity.RESULT_OK) {
                        val startIntent = Intent(context, RideTrackingService::class.java).apply { action = "ACTION_START_RIDE" }
                        ContextCompat.startForegroundService(context, startIntent)
                        Toast.makeText(context, "Ride tracking started", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Location must be enabled to start ride", Toast.LENGTH_SHORT).show()
                    }
                }

                val checkLocationSettings = {
                    val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000).build()
                    val builder = LocationSettingsRequest.Builder().addLocationRequest(locationRequest)
                    val client = LocationServices.getSettingsClient(context)
                    val task = client.checkLocationSettings(builder.build())

                    task.addOnSuccessListener {
                        if (isRideActive) {
                            // Stop the ride portion of the service
                            val stopIntent = Intent(context, RideTrackingService::class.java).apply { action = "ACTION_STOP_RIDE" }
                            context.startService(stopIntent)

                            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
                            val distance = RideStateManager.rideDistanceKm.value
                            val durationSec = RideStateManager.rideDurationSeconds.value
                            val points = RideStateManager.routePoints.value.map { RoutePoint(it.latitude, it.longitude) }

                            if (distance > 0.0 && durationSec > 0) {
                                val rideRecord = RideRecord(
                                    userId = uid, startTime = System.currentTimeMillis() - (durationSec * 1000),
                                    endTime = System.currentTimeMillis(), distanceKm = distance,
                                    durationMin = durationSec / 60, bumpCount = RideStateManager.bumpCount.value,
                                    routePoints = points, syncStatus = "Pending"
                                )
                                lifecycleScope.launch {
                                    val success = FirestoreManager.saveRide(rideRecord)
                                    if (success) {
                                        Toast.makeText(context, "Ride Saved: ${String.format("%.1f", distance)} km", Toast.LENGTH_LONG).show()
                                    }
                                }
                            } else {
                                Toast.makeText(context, "Ride stopped (Too short to save)", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            // Start the ride portion of the service
                            val startIntent = Intent(context, RideTrackingService::class.java).apply { action = "ACTION_START_RIDE" }
                            ContextCompat.startForegroundService(context, startIntent)
                            Toast.makeText(context, "Ride tracking started", Toast.LENGTH_SHORT).show()
                        }
                    }
                    task.addOnFailureListener { exception ->
                        if (exception is ResolvableApiException) {
                            try {
                                settingResultRequest.launch(IntentSenderRequest.Builder(exception.resolution).build())
                            } catch (sendEx: IntentSender.SendIntentException) {}
                        }
                    }
                }

                val locationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { permissions ->
                    val hasLoc = permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false) ||
                            permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false)
                    val hasBt = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                            permissions.getOrDefault(Manifest.permission.BLUETOOTH_SCAN, false)

                    hasLocationPermission = hasLoc && hasBt
                    if (hasLocationPermission) {
                        checkLocationSettings()
                    } else {
                        Toast.makeText(context, "Permissions required to track ride.", Toast.LENGTH_SHORT).show()
                    }
                }

                var lastAlertedPotholeId by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(currentLocation, notificationsEnabled) {
                    val currentLoc = currentLocation
                    if (notificationsEnabled && currentLoc != null && severePotholes.isNotEmpty()) {
                        val canPostNotifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                        if (!canPostNotifications) return@LaunchedEffect

                        var minDistance = Double.MAX_VALUE
                        var closestPotholeId: String? = null
                        var closestRoadName: String? = null

                        for (pothole in severePotholes) {
                            val distanceKm = RideStateManager.calculateHaversineDistance(
                                currentLoc.latitude, currentLoc.longitude, pothole.latitude, pothole.longitude
                            )
                            if (distanceKm < minDistance) {
                                minDistance = distanceKm
                                closestPotholeId = "${pothole.timestamp}_${pothole.latitude}"
                                closestRoadName = pothole.roadName
                            }
                        }

                        if (minDistance <= 0.1) {
                            if (lastAlertedPotholeId != closestPotholeId) {
                                val intent = Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP }
                                val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                                val builder = NotificationCompat.Builder(context, "RideTrackingChannel")
                                    .setSmallIcon(android.R.drawable.ic_dialog_alert)
                                    .setContentTitle("⚠️ HAZARD WARNING")
                                    .setContentText("Approaching ${closestRoadName?.ifBlank { "Unknown Road" }}!")
                                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                                    .setVibrate(longArrayOf(0, 500, 200, 500))
                                    .setContentIntent(pendingIntent).setAutoCancel(true)

                                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                                notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
                                lastAlertedPotholeId = closestPotholeId
                            }
                        } else if (minDistance > 0.15) {
                            lastAlertedPotholeId = null
                        }
                    }
                }

                val scaffoldBackground = if (isDarkMode) Color(0xFF121212) else BaseBackground

                Scaffold(
                    containerColor = scaffoldBackground, // <-- Use the conditional state variable here!
                    bottomBar = {
                        val isAuthScreen = currentRoute == Screen.Login.route || currentRoute == Screen.SignUp.route
                        if (!isAuthScreen && currentRoute != null) {
                            BottomNavBar(
                                navController = navController,
                                isRideActive = isRideActive,
                                onRideActionClick = {
                                    if (!hasLocationPermission) {
                                        val permissionsToRequest = mutableListOf(
                                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            permissionsToRequest.add(android.Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            permissionsToRequest.add(android.Manifest.permission.BLUETOOTH_SCAN)
                                            permissionsToRequest.add(android.Manifest.permission.BLUETOOTH_CONNECT)
                                        }
                                        locationPermissionLauncher.launch(permissionsToRequest.toTypedArray())
                                    } else {
                                        checkLocationSettings()
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Screen.Login.route
                        ) {
                            composable(Screen.Login.route) {
                                LoginScreen(
                                    onLoginClick = { navController.navigate(Screen.Home.route) { popUpTo(Screen.Login.route) { inclusive = true } } },
                                    onCreateAccountClick = { navController.navigate(Screen.SignUp.route) }
                                )
                            }
                            composable(Screen.SignUp.route) {
                                SignUpScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onSignUpSuccess = { navController.navigate(Screen.Home.route) { popUpTo(Screen.Login.route) { inclusive = true } } },
                                    onNavigateToLogin = { navController.navigate(Screen.Login.route) { popUpTo(Screen.Login.route) { inclusive = true } } }
                                )
                            }
                            composable(Screen.Home.route) { HomeScreen() }
                            composable(route = Screen.Map.route, deepLinks = listOf(navDeepLink { uriPattern = "mapalubak://share/{token}" })) {
                                MapScreen(hasLocationPermission = hasLocationPermission, isRideActive = isRideActive)
                            }
                            composable(Screen.Report.route) { ReportScreen() }
                            composable(Screen.Profile.route) {
                                ProfileScreen(
                                    isDarkMode = isDarkMode,
                                    onThemeChanged = { enabled ->
                                        isDarkMode = enabled
                                        prefs.edit().putBoolean("dark_mode", enabled).apply()
                                    },
                                    onLogoutClick = {
                                        // Stop active ride / BLE service cleanly
                                        context.stopService(Intent(context, RideTrackingService::class.java))
                                        // Sign out of Firebase and clear Remember Me session
                                        FirebaseAuth.getInstance().signOut()
                                        prefs.edit()
                                            .putBoolean("remember_me", false)
                                            .remove("login_time")
                                            .apply()
                                        navController.navigate(Screen.Login.route) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}