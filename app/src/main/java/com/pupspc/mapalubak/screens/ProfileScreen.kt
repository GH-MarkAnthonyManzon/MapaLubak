package com.pupspc.mapalubak.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.pupspc.mapalubak.data.FirestoreManager
import com.pupspc.mapalubak.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    onLogoutClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var notificationsEnabled by remember { mutableStateOf(true) }
    var dpwhSharingEnabled by remember { mutableStateOf(true) }
    var userFullName by remember { mutableStateOf("Loading...") }
    val coroutineScope = rememberCoroutineScope()
    val uid = FirebaseAuth.getInstance().currentUser?.uid

    LaunchedEffect(Unit) {
        if (uid != null) {
            val userRecord = FirestoreManager.getUser(uid)
            if (userRecord != null) {
                userFullName = userRecord.fullName.ifBlank { "Unknown Rider" }
                notificationsEnabled = userRecord.notificationsEnabled
                dpwhSharingEnabled = userRecord.dpwhConsent
            } else {
                userFullName = "Rider"
            }
        } else {
            userFullName = "Guest"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BaseBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 120.dp) // Bottom padding for navbar
    ) {
        // --- Profile Header Card ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Avatar Circle
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(elevation = 4.dp, shape = CircleShape, spotColor = Color(0xFFD1D1D8))
                        .clip(CircleShape)
                        .background(BaseBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "User Avatar",
                        tint = InkPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                // Name & Subtitle
                Column {
                    Text(
                        text = userFullName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Motorcycle Commuter",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TextMuted
                    )
                }
            }

            // Edit Profile Button
            Box(
                modifier = Modifier
                    .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), spotColor = Color(0xFFD1D1D8))
                    .clip(RoundedCornerShape(20.dp))
                    .background(BaseBackground)
                    .clickable { /* Edit Profile Action */ }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Edit Profile",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- Account Links Card Group ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 4.dp, shape = RoundedCornerShape(24.dp), spotColor = Color(0xFFD1D1D8)),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = BaseBackground)
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                ProfileMenuRow(
                    title = "Ride History",
                    subtitle = "48 rides",
                    onClick = { /* Navigate to Ride History */ }
                )
                HorizontalDivider(color = InsetGray, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))
                ProfileMenuRow(
                    title = "Manage Shared Links",
                    subtitle = "2 active",
                    onClick = { /* Navigate to Shared Links */ }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- App Settings Section ---
        SectionLabel(text = "APP SETTINGS")
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 4.dp, shape = RoundedCornerShape(24.dp), spotColor = Color(0xFFD1D1D8)),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = BaseBackground)
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                // Notifications Toggle Row
                ProfileToggleRow(
                    title = "Notifications",
                    checked = notificationsEnabled,
                    onCheckedChange = { 
                        notificationsEnabled = it 
                        uid?.let { id ->
                            coroutineScope.launch {
                                FirestoreManager.updateUserPreferences(id, notificationsEnabled, dpwhSharingEnabled)
                            }
                        }
                    }
                )

                HorizontalDivider(color = InsetGray, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

                // Permissions Info Row
                ProfileInfoRow(
                    title = "Permissions",
                    subtitle = "Location · Motion · Bluetooth",
                    statusText = "Granted",
                    isGranted = true
                )

                HorizontalDivider(color = InsetGray, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

                // DPWH Data Sharing Toggle Row
                ProfileToggleRow(
                    title = "DPWH Data Sharing",
                    subtitle = "Share anonymized detections",
                    checked = dpwhSharingEnabled,
                    onCheckedChange = { 
                        dpwhSharingEnabled = it 
                        uid?.let { id ->
                            coroutineScope.launch {
                                FirestoreManager.updateUserPreferences(id, notificationsEnabled, dpwhSharingEnabled)
                            }
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // --- Log Out Button ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp), spotColor = Color(0xFFD1D1D8))
                .clip(RoundedCornerShape(20.dp))
                .background(BaseBackground)
                .clickable { onLogoutClick() }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Log Out",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFF3B30) // Red accent for logout
            )
        }
    }
}

// --- Sub-Components ---

@Composable
fun ProfileMenuRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = TextMuted
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Open",
            tint = TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun ProfileToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextMuted
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = InkPrimary,
                checkedTrackColor = LimeAccent,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = InsetGray,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
fun ProfileInfoRow(
    title: String,
    subtitle: String,
    statusText: String,
    isGranted: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace,
                color = TextMuted
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isGranted) LimeAccent else Color(0xFFFF3B30))
            )
            Text(
                text = statusText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
        }
    }
}