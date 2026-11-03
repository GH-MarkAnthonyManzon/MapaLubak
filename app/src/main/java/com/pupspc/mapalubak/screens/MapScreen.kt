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
import android.location.Location
import android.location.LocationManager
import com.google.firebase.auth.FirebaseAuth
import com.pupspc.mapalubak.data.FirestoreManager
import com.pupspc.mapalubak.data.model.DetectionRecord
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.Marker
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.core.content.ContextCompat
import com.pupspc.mapalubak.state.RideStateManager
import com.pupspc.mapalubak.ui.theme.*
import com.pupspc.mapalubak.R
import androidx.core.graphics.drawable.toBitmap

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
    var detections by remember { mutableStateOf<List<DetectionRecord>>(emptyList()) }

    LaunchedEffect(selectedFilterTab) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        detections = if (selectedFilterTab == 0 && uid != null) {
            FirestoreManager.getDetections(uid)
        } else {
            FirestoreManager.getDetections(null)
        }
    }

    // REMOVED: val routePoints by RideStateManager.routePoints.collectAsStateWithLifecycle()
    // We remove the state observation from here so MapScreen does not recompose every second.

    // Decoupled Coroutine for High-Frequency Polyline Updates
    // This listens to routePoints and updates the map directly, WITHOUT triggering a Compose recomposition of the screen.
    LaunchedEffect(mapViewRef) {
        val map = mapViewRef ?: return@LaunchedEffect
        RideStateManager.routePoints.collect { points ->
            val polyline = map.overlays.filterIsInstance<Polyline>().firstOrNull() ?: Polyline().apply {
                outlinePaint.color = android.graphics.Color.GREEN
                outlinePaint.strokeWidth = 36f
                map.overlays.add(this)
            }
            if (polyline.actualPoints.size != points.size) {
                polyline.setPoints(points)
                map.invalidate()
            }
        }
    }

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

    // Decoupled Coroutine for High-Frequency Polyline Updates
    // This listens to routePoints and updates the map directly, WITHOUT triggering a Compose recomposition of the screen.
    LaunchedEffect(mapViewRef) {
        val map = mapViewRef ?: return@LaunchedEffect
        RideStateManager.routePoints.collect { points ->
            val polyline = map.overlays.filterIsInstance<Polyline>().firstOrNull() ?: Polyline().apply {
                outlinePaint.color = android.graphics.Color.GREEN
                outlinePaint.strokeWidth = 36f
                map.overlays.add(this)
            }
            if (polyline.actualPoints.size != points.size) {
                polyline.setPoints(points)
                map.invalidate()
            }
        }
    }

    // Decoupled Coroutine for Drawing Detections (Pin + Aura)
    LaunchedEffect(detections, mapViewRef) {
        val map = mapViewRef ?: return@LaunchedEffect

        // Remove existing hazard overlays (but keep the active ride route line!)
        val existingHazards = map.overlays.filter {
            (it is Polygon) || (it is Marker && it.title?.startsWith("Road:") == true)
        }
        map.overlays.removeAll(existingHazards)

        for (detection in detections) {
            val center = GeoPoint(detection.latitude, detection.longitude)

            // 1. Create the Soft Heat Aura (Polygon)
            val aura = Polygon(map)
            // CHANGED: 8.0 meters is the sweet spot. Visible from afar, but won't swallow the screen close up.
            aura.points = Polygon.pointsAsCircle(center, 8.0)

            val color = when (detection.severity.lowercase()) {
                "minor" -> android.graphics.Color.GREEN
                "moderate" -> android.graphics.Color.YELLOW
                "severe" -> android.graphics.Color.RED
                else -> android.graphics.Color.GRAY
            }

            aura.fillPaint.color = android.graphics.Color.argb(150, android.graphics.Color.red(color), android.graphics.Color.green(color), android.graphics.Color.blue(color))
            aura.outlinePaint.color = android.graphics.Color.TRANSPARENT

            // CHANGED: Force the aura to be visible on load. The MapListener will handle fading later.
            aura.isVisible = true
            map.overlays.add(aura)

            // 2. Create the Map Pin (Marker)
            val marker = Marker(map)
            marker.position = center
            marker.title = "Road: ${detection.roadName.ifBlank { "Unknown" }}"
            marker.snippet = "Severity: ${detection.severity.uppercase()}\nTime: ${java.util.Date(detection.timestamp)}"

            val iconRes = if (detection.severity.equals("severe", ignoreCase = true)) {
                R.drawable.ic_pin_severe
            } else {
                R.drawable.ic_pin_moderate
            }

            val originalDrawable = ContextCompat.getDrawable(context, iconRes)
            originalDrawable?.let {
                val bitmap = it.toBitmap(45, 60)
                marker.icon = android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
            }

            // CHANGED: Force the pin to be fully visible on load.
            marker.setAlpha(1.0f)

            map.overlays.add(marker)
        } // THIS closes the 'for' loop
    } // THIS closes the 'LaunchedEffect' block

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background) // Fallback background if map is loading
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

                    // Location overlay utilizing both GPS and Network providers for fast locks
                    val provider = GpsMyLocationProvider(ctx).apply {
                        addLocationSource(LocationManager.GPS_PROVIDER)
                        addLocationSource(LocationManager.NETWORK_PROVIDER)
                    }
                    
                    // Custom Overlay to filter out wild 300m Wi-Fi jumps from the UI and feed proximity engine
                    val locationOverlay = object : MyLocationNewOverlay(provider, this) {
                        override fun setLocation(location: Location?) {
                            // Relaxed to 100 meters to prevent dropping points while cruising on a motorcycle
                            if (location != null && location.hasAccuracy() && location.accuracy <= 100.0f) {
                                super.setLocation(location)
                                // Feed the global state so proximity alerts work even when a ride isn't active!
                                RideStateManager.addRoutePoint(GeoPoint(location.latitude, location.longitude))
                            }
                        }
                    }
                    
                    val riderDrawable = ContextCompat.getDrawable(ctx, R.drawable.ic_rider_circle)
                    riderDrawable?.let {
                        val bitmap = it.toBitmap(80, 80) // Scales the vector sharply to a crisp 80x80px marker
                        locationOverlay.setPersonIcon(bitmap)
                        locationOverlay.setDirectionArrow(bitmap, bitmap) // Replaces directional chevrons with your clean black circle
                    }
                    
                    this.overlays.add(locationOverlay)

                    // ADDED: Map Listener to handle fading pins on zoom out AND zoom in
                    this.addMapListener(object : org.osmdroid.events.MapListener {
                        override fun onScroll(event: org.osmdroid.events.ScrollEvent?): Boolean = false

                        override fun onZoom(event: org.osmdroid.events.ZoomEvent?): Boolean {
                            val zoom = event?.zoomLevel ?: return false

                            // Dual-Fade Logic for the Pin: Vanish when zoomed OUT (<13) and vanish when zoomed IN (>18.5)
                            val alpha = when {
                                zoom < 13.0 -> 0.0f
                                zoom in 13.0..14.0 -> (zoom - 13.0).toFloat()
                                zoom in 14.0..17.5 -> 1.0f
                                zoom in 17.5..18.5 -> (18.5 - zoom).toFloat()
                                else -> 0.0f
                            }

                            // Apply fading transparency ONLY to the Map Pins.
                            // The Polygon (colored circle) is ignored here, so it stays visible forever!
                            this@apply.overlays.forEach { overlay ->
                                if (overlay is Marker && overlay.title?.startsWith("Road:") == true) {
                                    overlay.setAlpha(alpha)
                                }
                            }

                            this@apply.invalidate()
                            return true
                        }
                    })
                }
            },
            update = { mapView ->
                // Toggle Tile Source between Street View and Satellite View
                mapView.setTileSource(if (isSatelliteMap) esriSatellite else TileSourceFactory.MAPNIK)

                // Handle Location Tracking
                val overlay = mapView.overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()
                if (hasLocationPermission) {
                    overlay?.enableMyLocation()
                    if (isRideActive) {
                        overlay?.enableFollowLocation()
                        // REMOVED: overlay?.myLocation?.let { mapView.controller.animateTo(it) } 
                        // Removing this stops the map from fighting the user when they try to pan.
                    }
                } else {
                    overlay?.disableMyLocation()
                    overlay?.disableFollowLocation()
                }
                
                // Polyline drawing is now handled in the LaunchedEffect above to prevent flickering!
            }
        )

        // --- FLOATING OVERLAY 1: Top Filter Pill ("My Detections" / "All Users") ---
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(30.dp), spotColor = Color.Black.copy(alpha = 0.15f))
                .clip(RoundedCornerShape(30.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // My Detections Tab
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (selectedFilterTab == 0) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { selectedFilterTab = 0 }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "My Detections",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedFilterTab == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            // All Users Tab
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (selectedFilterTab == 1) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { selectedFilterTab = 1 }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "All Users",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (selectedFilterTab == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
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
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Minor removed completely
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
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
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
                    .background(MaterialTheme.colorScheme.surface)
            )
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}