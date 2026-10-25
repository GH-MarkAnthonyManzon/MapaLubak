package com.pupspc.mapalubak.ui.navigation

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object SignUp : Screen("signup")
    data object Home : Screen("home")
    data object Map : Screen("map")
    data object Report : Screen("report")
    data object Profile : Screen("profile")
}