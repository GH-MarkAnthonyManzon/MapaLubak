package com.pupspc.mapalubak.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.pupspc.mapalubak.ui.theme.*

@Composable
fun BottomNavBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onRideActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp)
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
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavBarItem(
                    icon = Icons.Default.Home,
                    label = "HOME",
                    selected = selectedTab == 0,
                    onClick = { onTabSelected(0) }
                )
                NavBarItem(
                    icon = Icons.Default.Place,
                    label = "MAP",
                    selected = selectedTab == 1,
                    onClick = { onTabSelected(1) }
                )

                // Middle Gap for the floating circular play button
                Spacer(modifier = Modifier.width(56.dp))

                NavBarItem(
                    icon = Icons.Default.Info,
                    label = "REPORT",
                    selected = selectedTab == 2,
                    onClick = { onTabSelected(2) }
                )
                NavBarItem(
                    icon = Icons.Default.Person,
                    label = "PROFILE",
                    selected = selectedTab == 3,
                    onClick = { onTabSelected(3) }
                )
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
                .background(LimeAccent)
                .clickable { onRideActionClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Start Ride",
                tint = InkPrimary,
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