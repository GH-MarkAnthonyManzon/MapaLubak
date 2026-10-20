package com.pupspc.mapalubak.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.pupspc.mapalubak.ui.theme.*

@Composable
fun ReportScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BaseBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 120.dp) // Bottom padding so navbar doesn't cover content
    ) {
        // --- Header Section ---
        Text(
            text = "OCT 6 - OCT 12",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "This Week's Telemetry",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = InkPrimary,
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
                value = "9"
            )
            ReportStatCard(
                modifier = Modifier.weight(1.1f),
                label = "DISTANCE",
                value = "84.3",
                unit = "km"
            )
            ReportStatCard(
                modifier = Modifier.weight(1f),
                label = "DETECTIONS",
                value = "54"
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // --- Daily Detections Bar Chart Card ---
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
                    SectionLabel(text = "DAILY DETECTIONS")
                    Text(
                        text = "14 on Thu",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Bar Chart Columns (M, T, W, T, F, S, S)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    TelemetryBar(day = "M", heightFraction = 0.35f, isActive = false)
                    TelemetryBar(day = "T", heightFraction = 0.5f, isActive = false)
                    TelemetryBar(day = "W", heightFraction = 0.2f, isActive = false)
                    TelemetryBar(day = "T", heightFraction = 0.95f, isActive = true) // Thursday peak
                    TelemetryBar(day = "F", heightFraction = 0.75f, isActive = true) // Friday high
                    TelemetryBar(day = "S", heightFraction = 0.15f, isActive = false)
                    TelemetryBar(day = "S", heightFraction = 0.4f, isActive = false)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- Activity Log Section ---
        SectionLabel(text = "ACTIVITY LOG")
        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ActivityLogCard(
                title = "Mon · Home → Ortigas",
                subtitle = "12.4 km · 14 bumps",
                syncStatus = "Synced to DPWH/LGU",
                isSynced = true
            )
            ActivityLogCard(
                title = "Sun · Cavite loop",
                subtitle = "31.8 km · 7 bumps",
                syncStatus = "Synced to DPWH/LGU",
                isSynced = true
            )
            ActivityLogCard(
                title = "Fri · Aguinaldo Hwy",
                subtitle = "18.2 km · 11 bumps",
                syncStatus = "Synced to DPWH/LGU",
                isSynced = true
            )
            ActivityLogCard(
                title = "Thu · Commute",
                subtitle = "8.1 km · 14 bumps",
                syncStatus = "Pending",
                isSynced = false
            )
        }
    }
}

// --- Sub-Components ---

@Composable
fun ReportStatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    unit: String? = null
) {
    Card(
        modifier = modifier
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp), spotColor = Color(0xFFD1D1D8)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = BaseBackground)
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
                color = TextMuted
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
                    color = InkPrimary
                )
                if (unit != null) {
                    Text(
                        text = unit,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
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
                .background(InsetGray),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Filled portion of the bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(heightFraction)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isActive) LimeAccent else InkPrimary.copy(alpha = 0.75f))
            )
        }

        Text(
            text = day,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = TextMuted
        )
    }
}

@Composable
fun ActivityLogCard(
    title: String,
    subtitle: String,
    syncStatus: String,
    isSynced: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 3.dp, shape = RoundedCornerShape(20.dp), spotColor = Color(0xFFD1D1D8))
            .clip(RoundedCornerShape(20.dp))
            .background(BaseBackground)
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
                    color = InkPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Sync Status Badge Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(InkPrimary)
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
                            .background(if (isSynced) LimeAccent else TextMuted)
                    )
                    Text(
                        text = syncStatus,
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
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
        color = TextMuted,
        modifier = modifier
    )
}