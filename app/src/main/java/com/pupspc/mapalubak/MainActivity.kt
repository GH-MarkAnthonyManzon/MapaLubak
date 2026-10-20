package com.pupspc.mapalubak

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.pupspc.mapalubak.components.BottomNavBar
import com.pupspc.mapalubak.screens.HomeScreen
import com.pupspc.mapalubak.screens.LoginScreen
import com.pupspc.mapalubak.screens.SignUpScreen
import com.pupspc.mapalubak.ui.theme.BaseBackground
import com.pupspc.mapalubak.ui.theme.MapaLubakTheme
import com.pupspc.mapalubak.screens.MapScreen
import com.pupspc.mapalubak.screens.ReportScreen
import com.pupspc.mapalubak.screens.ProfileScreen

enum class AppScreen {
    LOGIN,
    SIGNUP,
    HOME,
    MAP,
    REPORT,
    PROFILE
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MapaLubakTheme {
                var currentScreen by remember { mutableStateOf(AppScreen.LOGIN) }
                var selectedTab by remember { mutableStateOf(0) }

                Scaffold(
                    containerColor = BaseBackground
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentScreen) {
                            AppScreen.LOGIN -> {
                                LoginScreen(
                                    onLoginClick = { currentScreen = AppScreen.HOME },
                                    onCreateAccountClick = { currentScreen = AppScreen.SIGNUP }
                                )
                            }
                            AppScreen.SIGNUP -> {
                                SignUpScreen(
                                    onBackClick = { currentScreen = AppScreen.LOGIN },
                                    onSignUpSuccess = { currentScreen = AppScreen.HOME },
                                    onNavigateToLogin = { currentScreen = AppScreen.LOGIN }
                                )
                            }
                            AppScreen.HOME -> {
                                HomeScreen()
                            }
                            AppScreen.MAP -> {
                                MapScreen()
                            }
                            AppScreen.REPORT -> {
                                ReportScreen()
                            }
                            AppScreen.PROFILE -> {
                                ProfileScreen()
                            }
                        }

                        // Bottom navigation bar is hidden on auth screens
                        if (currentScreen != AppScreen.LOGIN && currentScreen != AppScreen.SIGNUP) {
                            BottomNavBar(
                                selectedTab = selectedTab,
                                onTabSelected = { tabIndex ->
                                    selectedTab = tabIndex
                                    currentScreen = when (tabIndex) {
                                        0 -> AppScreen.HOME
                                        1 -> AppScreen.MAP
                                        2 -> AppScreen.REPORT
                                        else -> AppScreen.PROFILE
                                    }
                                },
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