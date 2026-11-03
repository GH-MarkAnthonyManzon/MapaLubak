package com.pupspc.mapalubak.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.auth.FirebaseAuth
import com.pupspc.mapalubak.data.FirestoreManager
import com.pupspc.mapalubak.data.model.DetectionRecord
import com.pupspc.mapalubak.state.RideStateManager
import com.pupspc.mapalubak.service.RideTrackingService
import com.pupspc.mapalubak.ui.theme.*

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var userName by remember { mutableStateOf("Rider") }
    var activeProximityAlert by remember { mutableStateOf<DetectionRecord?>(null) }

    val durationSeconds by RideStateManager.rideDurationSeconds.collectAsStateWithLifecycle()
    val distanceKm by RideStateManager.rideDistanceKm.collectAsStateWithLifecycle()
    val bumpCount by RideStateManager.bumpCount.collectAsStateWithLifecycle()

    // Live UI states driven by the StateManager
    val isDeviceConnected by RideStateManager.isDeviceConnected.collectAsStateWithLifecycle()
    val isSensorActive by RideStateManager.isSensorActive.collectAsStateWithLifecycle()

    val formattedDuration = String.format("%02d:%02d", durationSeconds / 60, durationSeconds % 60)
    val formattedDistance = String.format("%.1f", distanceKm)

    LaunchedEffect(Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            val userRecord = FirestoreManager.getUser(uid)
            if (userRecord != null && userRecord.fullName.isNotBlank()) {
                userName = userRecord.fullName.split(" ").firstOrNull() ?: "Rider"
            }
        }
        val allPotholes = FirestoreManager.getDetections(null)
        RideStateManager.updateSeverePotholes(allPotholes)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BaseBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 120.dp)
    ) {
        // Greeting Header & Status Tags
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "Ride safe,\n${userName}.",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = InkPrimary,
                lineHeight = 32.sp
            )

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Pill syncs perfectly with physical ESP32 connection
                StatusPill(
                    label = if (isDeviceConnected) "ESP32 Connected" else "ESP32 Disconnected",
                    dotColor = if (isDeviceConnected) LimeAccent else Color.Red
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Sensor Node Status Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(26.dp), spotColor = Color(0xFFD1D1D8)),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = BaseBackground)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        SectionLabel(text = "SENSOR NODE STATUS")
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isSensorActive) "ACTIVE" else "PAUSED",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = InkPrimary
                            )
                            if (isSensorActive) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(LimeAccent)
                                )
                            }
                        }
                    }

                    // Toggling the switch strictly controls the hardware connection
                    Switch(
                        checked = isSensorActive,
                        onCheckedChange = { newState ->
                            RideStateManager.setSensorActive(newState)

                            val actionStr = if (newState) "ACTION_CONNECT_ESP" else "ACTION_DISCONNECT_ESP"
                            val intent = Intent(context, RideTrackingService::class.java).apply {
                                action = actionStr
                            }
                            ContextCompat.startForegroundService(context, intent)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = BaseBackground,
                            checkedTrackColor = LimeAccent,
                            uncheckedThumbColor = Color.Gray,
                            uncheckedTrackColor = InsetGray
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(InsetGray)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = if (isSensorActive) "Sampling accelerometer @ 100 Hz" else "Sampling halted · tap to resume",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = InkPrimary.copy(alpha = 0.75f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Current Ride 3-Card Grid
        SectionLabel(text = "CURRENT RIDE")
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                modifier = Modifier.weight(1f),
                label = "DURATION",
                value = formattedDuration,
                unit = "min",
                isDark = false
            )
            StatCard(
                modifier = Modifier.weight(1f),
                label = "DISTANCE",
                value = formattedDistance,
                unit = "km",
                isDark = false
            )
            StatCard(
                modifier = Modifier.weight(1f),
                label = "ABNORMAL",
                value = bumpCount.toString(),
                unit = "Bumps",
                isDark = true
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Hazard Inset Card (Proximity Alert)
        if (activeProximityAlert != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(InsetGray)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Alert",
                        tint = when (activeProximityAlert?.severity?.lowercase()) {
                            "severe" -> Color.Red
                            "moderate" -> Color.Yellow
                            else -> LimeAccent
                        },
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "${activeProximityAlert?.severity?.uppercase() ?: "UNKNOWN"} HAZARD: ${activeProximityAlert?.roadName?.ifBlank { "Unknown Road" }}",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Approaching within 100m",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, dotColor: Color) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = BaseBackground,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkPrimary
            )
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    unit: String,
    isDark: Boolean
) {
    Card(
        modifier = modifier.shadow(
            elevation = if (isDark) 4.dp else 2.dp,
            shape = RoundedCornerShape(20.dp),
            spotColor = Color(0xFFD1D1D8)
        ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) InkPrimary else BaseBackground
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = if (isDark) LimeAccent else TextMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isDark) BaseBackground else InkPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = unit,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDark) BaseBackground.copy(alpha = 0.6f) else TextMuted
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 10.5.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = TextMuted
    )
}