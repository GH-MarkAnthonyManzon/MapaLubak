package com.pupspc.mapalubak.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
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
import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import com.pupspc.mapalubak.ui.theme.*

object MapStateManager {
    var lastKnownCenter: GeoPoint? = null
    var lastKnownZoom: Double = 15.0
}

@SuppressLint("MissingPermission")
@Composable
fun MapScreen(
    hasLocationPermission: Boolean,
    isRideActive: Boolean,
    modifier: Modifier = Modifier
) {
    var selectedFilterTab by remember { mutableIntStateOf(0) } // 0 = My Detections, 1 = All Users
    var isSatelliteMap by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            mapViewRef?.let {
                MapStateManager.lastKnownCenter = it.mapCenter as? GeoPoint
                MapStateManager.lastKnownZoom = it.zoomLevelDouble
            }
        }
    }

    // Initialize osmdroid configuration synchronously before rendering map
    Configuration.getInstance().apply {
        load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        userAgentValue = context.packageName
        tileDownloadThreads = 8
        tileFileSystemThreads = 8
        tileDownloadMaxQueueSize = 40
        tileFileSystemMaxQueueSize = 40
    }

    val esriSatellite = remember {
        object : OnlineTileSourceBase(
            "EsriWorldImagery", 0, 18, 256, "",
            arrayOf(
                "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/",
                "https://services.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"
            )
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                return baseUrl + MapTileIndex.getZoom(pMapTileIndex) + "/" +
                        MapTileIndex.getY(pMapTileIndex) + "/" +
                        MapTileIndex.getX(pMapTileIndex)
            }
        }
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
                    mapViewRef = this
                    isTilesScaledToDpi = true
                    // Hide the built-in +/- zoom buttons to avoid UI overlapping
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    
                    var initialPoint = MapStateManager.lastKnownCenter
                    if (initialPoint == null && hasLocationPermission) {
                        try {
                            val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                            val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) 
                                ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                            if (loc != null) {
                                initialPoint = GeoPoint(loc.latitude, loc.longitude)
                            }
                        } catch (_: Exception) {
                            // Ignored
                        }
                    }
                    controller.setZoom(MapStateManager.lastKnownZoom)
                    controller.setCenter(initialPoint ?: GeoPoint(14.5995, 120.9842))

                    // Location overlay utilizing both GPS and Network provider (for indoor/urban fixes)
                    val provider = GpsMyLocationProvider(ctx).apply {
                        addLocationSource(LocationManager.NETWORK_PROVIDER)
                    }
                    val locationOverlay = MyLocationNewOverlay(provider, this)
                    this.overlays.add(locationOverlay)

                    if (hasLocationPermission) {
                        locationOverlay.enableMyLocation()
                        if (isRideActive) {
                            locationOverlay.enableFollowLocation()
                        }
                        locationOverlay.runOnFirstFix {
                            post {
                                locationOverlay.myLocation?.let { controller.setCenter(it) }
                            }
                        }
                    }
                }
            },
            update = { mapView ->
                // Toggle Tile Source between Street View and Satellite View
                mapView.setTileSource(if (isSatelliteMap) esriSatellite else TileSourceFactory.MAPNIK)

                val overlay = mapView.overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()
                if (hasLocationPermission) {
                    overlay?.enableMyLocation()
                    if (isRideActive) {
                        overlay?.enableFollowLocation()
                        overlay?.myLocation?.let { mapView.controller.animateTo(it) }
                    }
                } else {
                    overlay?.disableMyLocation()
                    overlay?.disableFollowLocation()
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

        // --- FLOATING OVERLAY 3: Map Style Toggle FAB ---
        FloatingActionButton(
            onClick = { isSatelliteMap = !isSatelliteMap },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            containerColor = LimeAccent,
            contentColor = InkPrimary
        ) {
            Icon(
                imageVector = Icons.Default.Layers,
                contentDescription = "Toggle Map Style"
            )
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