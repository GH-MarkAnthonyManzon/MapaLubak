package com.pupspc.mapalubak.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.pupspc.mapalubak.ui.navigation.Screen
import com.pupspc.mapalubak.ui.theme.*

@Composable
fun BottomNavBar(
    navController: NavController,
    isRideActive: Boolean,
    onRideActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    fun navigateToTopLevel(route: String) {
        navController.navigate(route) {
            // Pop up to Home screen to avoid building a massive back stack
            popUpTo(Screen.Home.route) {
                saveState = true
            }
            // Avoid multiple copies of the same destination when reselecting
            launchSingleTop = true
            // Restore state when reselecting a previously selected item
            restoreState = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 18.dp, bottom = 24.dp)
    ) {
        // Rounded Navigation Bar Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(68.dp)
                .shadow(elevation = 8.dp, shape = RoundedCornerShape(32.dp), spotColor = Color(0xFFD1D1D8)),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = BaseBackground)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Side (Home & Map)
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavBarItem(
                        icon = Icons.Default.Home,
                        label = "HOME",
                        selected = currentRoute == Screen.Home.route,
                        onClick = { navigateToTopLevel(Screen.Home.route) }
                    )
                    NavBarItem(
                        icon = Icons.Default.Place,
                        label = "MAP",
                        selected = currentRoute == Screen.Map.route,
                        onClick = { navigateToTopLevel(Screen.Map.route) }
                    )
                }

                // Middle Gap for the floating circular play button
                Spacer(modifier = Modifier.width(64.dp))

                // Right Side (Report & Profile)
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavBarItem(
                        icon = Icons.Default.Info,
                        label = "REPORT",
                        selected = currentRoute == Screen.Report.route,
                        onClick = { navigateToTopLevel(Screen.Report.route) }
                    )
                    NavBarItem(
                        icon = Icons.Default.Person,
                        label = "PROFILE",
                        selected = currentRoute == Screen.Profile.route,
                        onClick = { navigateToTopLevel(Screen.Profile.route) }
                    )
                }
            }
        }

        // Elevated Floating Play / Start Ride Button
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-18).dp)
                .size(64.dp)
                .shadow(elevation = 8.dp, shape = CircleShape, spotColor = LimeAccent)
                .clip(CircleShape)
                .background(if (isRideActive) Color(0xFFFF3B30) else LimeAccent)
                .clickable { onRideActionClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isRideActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = if (isRideActive) "Stop Ride" else "Start Ride",
                tint = if (isRideActive) Color.White else InkPrimary,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun NavBarItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) InkPrimary else TextMuted,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = if (selected) InkPrimary else TextMuted
        )
        if (selected) {
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(LimeAccent)
            )
        }
    }
}