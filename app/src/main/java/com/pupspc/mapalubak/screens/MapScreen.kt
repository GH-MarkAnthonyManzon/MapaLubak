package com.pupspc.mapalubak.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.preference.PreferenceManager
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import com.pupspc.mapalubak.ui.theme.*

@Composable
fun MapScreen(
    hasLocationPermission: Boolean,
    modifier: Modifier = Modifier
) {
    var selectedFilterTab by remember { mutableStateOf(0) } // 0 = My Detections, 1 = All Users
    val context = LocalContext.current

    // Initialize osmdroid configuration
    LaunchedEffect(Unit) {
        Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BaseBackground) // Fallback background if map is loading
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    
                    // Default map location: Manila, Philippines
                    controller.setZoom(15.0)
                    controller.setCenter(GeoPoint(14.5995, 120.9842))
                }
            }
        )

        // --- FLOATING OVERLAY 1: Top Filter Pill ("My Detections" / "All Users") ---
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(30.dp), spotColor = Color.Black.copy(alpha = 0.15f))
                .clip(RoundedCornerShape(30.dp))
                .background(BaseBackground)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // My Detections Tab
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (selectedFilterTab == 0) LimeAccent else Color.Transparent)
                    .clickable { selectedFilterTab = 0 }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "My Detections",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
            }

            // All Users Tab
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (selectedFilterTab == 1) LimeAccent else Color.Transparent)
                    .clickable { selectedFilterTab = 1 }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "All Users",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (selectedFilterTab == 1) InkPrimary else TextMuted
                )
            }
        }

        // --- FLOATING OVERLAY 2: Top-Left Severity Legend Card ---
        Card(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 80.dp, start = 16.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(20.dp), spotColor = Color.Black.copy(alpha = 0.1f)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = BaseBackground)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LegendItem(color = LimeAccent, label = "Minor")
                LegendItem(color = Color(0xFFFFCC00), label = "Moderate")
                LegendItem(color = Color(0xFFFF3B30), label = "Severe")
            }
        }
    }
}

@Composable
fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        ) {
            // Inner dot to mimic map pin aesthetic
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(InkPrimary)
            )
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            color = InkPrimary
        )
    }
}