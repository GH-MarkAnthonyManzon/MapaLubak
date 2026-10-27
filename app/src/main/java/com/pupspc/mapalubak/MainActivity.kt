package com.pupspc.mapalubak

import android.content.IntentSender
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pupspc.mapalubak.components.BottomNavBar
import com.pupspc.mapalubak.screens.HomeScreen
import com.pupspc.mapalubak.screens.LoginScreen
import com.pupspc.mapalubak.screens.MapScreen
import com.pupspc.mapalubak.screens.ProfileScreen
import com.pupspc.mapalubak.screens.ReportScreen
import com.pupspc.mapalubak.screens.SignUpScreen
import com.pupspc.mapalubak.ui.navigation.Screen
import com.pupspc.mapalubak.ui.theme.BaseBackground
import com.pupspc.mapalubak.ui.theme.MapaLubakTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MapaLubakTheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                
                var isRideActive by remember { mutableStateOf(false) }

                val context = LocalContext.current
                var hasLocationPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                    )
                }

                val locationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { permissions ->
                    hasLocationPermission = permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false) ||
                                            permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false)
                }

                val settingResultRequest = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult()
                ) { activityResult ->
                    if (activityResult.resultCode == android.app.Activity.RESULT_OK) {
                        isRideActive = true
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
                            isRideActive = false
                            Toast.makeText(context, "Ride stopped", Toast.LENGTH_SHORT).show()
                        } else {
                            isRideActive = true
                            Toast.makeText(context, "Ride tracking started", Toast.LENGTH_SHORT).show()
                        }
                    }
                    task.addOnFailureListener { exception ->
                        if (exception is ResolvableApiException) {
                            try {
                                settingResultRequest.launch(IntentSenderRequest.Builder(exception.resolution).build())
                            } catch (sendEx: IntentSender.SendIntentException) {
                                // Ignore
                            }
                        } else {
                            Toast.makeText(context, "Location settings are inadequate", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                Scaffold(
                    containerColor = BaseBackground,
                    bottomBar = {
                        val isAuthScreen = currentRoute == Screen.Login.route || currentRoute == Screen.SignUp.route
                        if (!isAuthScreen && currentRoute != null) {
                            BottomNavBar(
                                navController = navController,
                                isRideActive = isRideActive,
                                onRideActionClick = { 
                                    if (!hasLocationPermission) {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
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
                                    onLoginClick = {
                                        navController.navigate(Screen.Home.route) {
                                            popUpTo(Screen.Login.route) { inclusive = true }
                                        }
                                    },
                                    onCreateAccountClick = { navController.navigate(Screen.SignUp.route) }
                                )
                            }
                            composable(Screen.SignUp.route) {
                                SignUpScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onSignUpSuccess = {
                                        navController.navigate(Screen.Home.route) {
                                            popUpTo(Screen.Login.route) { inclusive = true }
                                        }
                                    },
                                    onNavigateToLogin = {
                                        navController.navigate(Screen.Login.route) {
                                            popUpTo(Screen.Login.route) { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable(Screen.Home.route) {
                                HomeScreen()
                            }
                            composable(Screen.Map.route) {
                                MapScreen(
                                    hasLocationPermission = hasLocationPermission,
                                    isRideActive = isRideActive
                                )
                            }
                            composable(Screen.Report.route) {
                                ReportScreen()
                            }
                            composable(Screen.Profile.route) {
                                ProfileScreen(
                                    onLogoutClick = {
                                        navController.navigate(Screen.Login.route) {
                                            // Pop Home (and anything on top of it) to clear the authenticated stack
                                            popUpTo(Screen.Home.route) { inclusive = true }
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