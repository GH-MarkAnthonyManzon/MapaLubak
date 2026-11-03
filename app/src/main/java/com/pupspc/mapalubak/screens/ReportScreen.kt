package com.pupspc.mapalubak.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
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
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import com.google.firebase.auth.FirebaseAuth
import com.pupspc.mapalubak.data.FirestoreManager
import com.pupspc.mapalubak.data.model.DetectionRecord
import com.pupspc.mapalubak.data.model.RideRecord
import com.pupspc.mapalubak.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ReportScreen(
    modifier: Modifier = Modifier
) {
    var rides by remember { mutableStateOf<List<RideRecord>>(emptyList()) }
    var detections by remember { mutableStateOf<List<DetectionRecord>>(emptyList()) }
    var currentWeekText by remember { mutableStateOf("Loading...") }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    val isDark = isSystemInDarkTheme()
    val shadowColor = if (isDark) Color.Black else Color(0xFFD1D1D8)

    LaunchedEffect(Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            rides = FirestoreManager.getUserRides(uid)
            detections = FirestoreManager.getDetections(uid)
        }
        
        // Calculate the current week (Sunday to Saturday)
        val calendar = Calendar.getInstance()
        
        // Find the most recent Sunday
        while (calendar.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY) {
            calendar.add(Calendar.DATE, -1)
        }
        
        val format = SimpleDateFormat("MMM d", Locale.getDefault())
        val startOfWeek = format.format(calendar.time).uppercase(Locale.getDefault())
        
        // Add 6 days to get Saturday
        calendar.add(Calendar.DATE, 6)
        val endOfWeek = format.format(calendar.time).uppercase(Locale.getDefault())
        
        currentWeekText = "$startOfWeek - $endOfWeek"
    }

    val totalDistance = rides.sumOf { it.distanceKm }
    val formattedDistance = String.format("%.1f", totalDistance)

    // Calculate daily detections for the bar chart
    val dailyCounts = IntArray(7) // Mon=0, Tue=1, ..., Sun=6
    val calendar = Calendar.getInstance()
    var maxDailyDetections = 0
    var peakDayIndex = -1

    for (d in detections) {
        calendar.timeInMillis = d.timestamp
        // Calendar.DAY_OF_WEEK returns Sun=1, Mon=2, ... Sat=7. Convert to Mon=0...Sun=6.
        val dayIndex = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
        dailyCounts[dayIndex]++
    }

    for (i in dailyCounts.indices) {
        if (dailyCounts[i] > maxDailyDetections) {
            maxDailyDetections = dailyCounts[i]
            peakDayIndex = i
        }
    }

    val daysOfWeek = listOf("M", "T", "W", "T", "F", "S", "S")
    val peakDayName = if (peakDayIndex != -1) listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")[peakDayIndex] else ""

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 120.dp) // Bottom padding so navbar doesn't cover content
    ) {
        // --- Header Section ---
        Text(
            text = currentWeekText,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "This Week's Telemetry",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            lineHeight = 32.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        // --- Summary Stat Cards Row ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ReportStatCard(
                modifier = Modifier.weight(1f),
                label = "RIDES",
                value = rides.size.toString(),
                shadowColor = shadowColor
            )
            ReportStatCard(
                modifier = Modifier.weight(1.1f),
                label = "DISTANCE",
                value = formattedDistance,
                unit = "km",
                shadowColor = shadowColor
            )
            ReportStatCard(
                modifier = Modifier.weight(1f),
                label = "DETECTIONS",
                value = detections.size.toString(),
                shadowColor = shadowColor
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // --- Daily Detections Bar Chart Card ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(26.dp), spotColor = shadowColor),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel(text = "DAILY DETECTIONS")
                    Text(
                        text = if (maxDailyDetections > 0) "$maxDailyDetections on $peakDayName" else "No Data",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Bar Chart Columns (M, T, W, T, F, S, S)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    for (i in 0 until 7) {
                        val fraction = if (maxDailyDetections > 0) dailyCounts[i].toFloat() / maxDailyDetections else 0f
                        // Prevent the bar from completely disappearing if it's 0, give it a tiny height
                        val visualFraction = if (fraction < 0.05f) 0.05f else fraction
                        TelemetryBar(
                            day = daysOfWeek[i],
                            heightFraction = visualFraction,
                            isActive = (i == peakDayIndex && maxDailyDetections > 0)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- Activity Log Section ---
        SectionLabel(text = "ACTIVITY LOG")
        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (rides.isEmpty()) {
                Text(
                    text = "No rides recorded yet.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                val dateFormat = SimpleDateFormat("EEE", Locale.getDefault())
                rides.forEach { ride ->
                    val dayStr = dateFormat.format(Date(ride.startTime))
                    val distStr = String.format("%.1f", ride.distanceKm)
                    ActivityLogCard(
                        title = "$dayStr · Ride Session",
                        subtitle = "$distStr km · ${ride.bumpCount} bumps",
                        syncStatus = ride.syncStatus,
                        isSynced = ride.syncStatus != "Pending",
                        shadowColor = shadowColor,
                        onShareClick = {
                            coroutineScope.launch {
                                // ride.userId acts as the rideId for now until we add a proper ID field to RideRecord
                                // For true uniqueness, we use startTime to generate a pseudo-ID if rideId isn't on the model
                                val pseudoRideId = ride.userId + "_" + ride.startTime 
                                val link = FirestoreManager.generateShareLink(pseudoRideId, ride.userId)
                                if (link != null) {
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, "Check out my ride on MapaLubak: $link")
                                        type = "text/plain"
                                    }
                                    val shareIntent = Intent.createChooser(sendIntent, "Share Ride")
                                    context.startActivity(shareIntent)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

// --- Sub-Components ---

@Composable
fun ReportStatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    unit: String? = null,
    shadowColor: Color
) {
    Card(
        modifier = modifier
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp), spotColor = shadowColor),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = value,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                if (unit != null) {
                    Text(
                        text = unit,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TelemetryBar(
    day: String,
    heightFraction: Float,
    isActive: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Pill-shaped container representing the bar track
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(110.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Filled portion of the bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(heightFraction)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
            )
        }

        Text(
            text = day,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
        )
    }
}

@Composable
fun ActivityLogCard(
    title: String,
    subtitle: String,
    syncStatus: String,
    isSynced: Boolean,
    shadowColor: Color,
    onShareClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 3.dp, shape = RoundedCornerShape(20.dp), spotColor = shadowColor)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onShareClick != null) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share Ride",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onShareClick() }
                    )
                }

                // Sync Status Badge Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.onSurface)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSynced -> MaterialTheme.colorScheme.primary
                                        syncStatus.equals("Pending", ignoreCase = true) -> WarningAmber
                                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                                    }
                                )
                        )
                        Text(
                            text = syncStatus,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.surface
                        )
                    }
                }
            }
        }
    }

}
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
        modifier = modifier
    )
}