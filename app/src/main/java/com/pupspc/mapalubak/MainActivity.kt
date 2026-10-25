package com.pupspc.mapalubak

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

                Scaffold(
                    containerColor = BaseBackground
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
                                MapScreen()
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

                        // Bottom navigation bar is hidden on auth screens
                        val isAuthScreen = currentRoute == Screen.Login.route || currentRoute == Screen.SignUp.route
                        
                        // We only show the BottomNavBar if it's not an auth screen and we have a valid route
                        if (!isAuthScreen && currentRoute != null) {
                            BottomNavBar(
                                navController = navController,
                                onRideActionClick = { /* Start ride trigger */ },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }
    }
}