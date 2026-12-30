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

import androidx.compose.ui.draw.rotate

import androidx.compose.ui.draw.shadow

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.text.font.FontFamily

import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.unit.dp

import androidx.compose.ui.unit.sp

import com.google.firebase.auth.FirebaseAuth

import com.pupspc.mapalubak.data.FirestoreManager

import com.pupspc.mapalubak.data.model.RideRecord
import com.pupspc.mapalubak.state.RideStateManager
import com.pupspc.mapalubak.ui.theme.*
import kotlinx.coroutines.launch
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import java.text.SimpleDateFormat

import java.util.Date

import java.util.Locale



@Composable

fun ProfileScreen(

    isDarkMode: Boolean,

    onThemeChanged: (Boolean) -> Unit,

    onLogoutClick: () -> Unit = {},

    modifier: Modifier = Modifier

) {

    val notificationsEnabled by RideStateManager.notificationsEnabled.collectAsStateWithLifecycle()

    var dpwhSharingEnabled by remember { mutableStateOf(true) }

    var userFullName by remember { mutableStateOf("Loading...") }

    var rideCount by remember { mutableIntStateOf(0) }

    var sharedLinksCount by remember { mutableIntStateOf(0) }
    
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var tempNameInput by remember { mutableStateOf("") }
    var isSavingName by remember { mutableStateOf(false) }
    
    var isRideHistoryExpanded by remember { mutableStateOf(false) }

    var isSharedLinksExpanded by remember { mutableStateOf(false) }

    var ridesList by remember { mutableStateOf<List<RideRecord>>(emptyList()) }

    var sharedLinksList by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }



    val coroutineScope = rememberCoroutineScope()

    val uid = FirebaseAuth.getInstance().currentUser?.uid
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("mapalubak_prefs", Context.MODE_PRIVATE) }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun computePermissionState(): Pair<Boolean, String> {
        val hasLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasBluetooth = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED)
        val hasNotifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        val missing = mutableListOf<String>()
        if (!hasLocation) missing.add("Location")
        if (!hasBluetooth) missing.add("Bluetooth")
        if (!hasNotifications) missing.add("Alerts")

        return if (missing.isEmpty()) {
            true to "Granted"
        } else {
            false to "Missing (${missing.size})"
        }
    }

    var permissionState by remember { mutableStateOf(computePermissionState()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionState = computePermissionState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }



    // Dynamic theme colors

    val backgroundColor = MaterialTheme.colorScheme.background

    val surfaceColor = MaterialTheme.colorScheme.surface

    val textColor = MaterialTheme.colorScheme.onBackground

    val primaryColor = MaterialTheme.colorScheme.primary

    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    val insetColor = MaterialTheme.colorScheme.surfaceVariant

    val shadowColor = if (backgroundColor == Color(0xFF121212)) Color.Black else Color(0xFFD1D1D8)



    LaunchedEffect(Unit) {

        if (uid != null) {

            val userRecord = FirestoreManager.getUser(uid)

            if (userRecord != null) {

                userFullName = userRecord.fullName.ifBlank { "Unknown Rider" }

                RideStateManager.setNotificationsEnabled(userRecord.notificationsEnabled)
                prefs.edit().putBoolean("notifications_enabled", userRecord.notificationsEnabled).apply()

                dpwhSharingEnabled = userRecord.dpwhConsent

            } else {

                userFullName = "Rider"

            }



            ridesList = FirestoreManager.getUserRides(uid)

            rideCount = ridesList.size



            sharedLinksList = FirestoreManager.getSharedLinks(uid)

            sharedLinksCount = sharedLinksList.size

        } else {

            userFullName = "Guest"

        }

    }



    Column(

        modifier = modifier

            .fillMaxSize()

            .background(backgroundColor)

            .verticalScroll(rememberScrollState())

            .padding(horizontal = 20.dp)

            .padding(top = 24.dp, bottom = 120.dp)

    ) {

        // --- Profile Header Card ---

        Row(

            modifier = Modifier.fillMaxWidth(),

            horizontalArrangement = Arrangement.SpaceBetween,

            verticalAlignment = Alignment.CenterVertically

        ) {

            Row(

                modifier = Modifier.weight(1f),

                verticalAlignment = Alignment.CenterVertically,

                horizontalArrangement = Arrangement.spacedBy(16.dp)

            ) {

                // Avatar Circle

                Box(

                    modifier = Modifier

                        .size(72.dp)

                        .shadow(elevation = 4.dp, shape = CircleShape, spotColor = shadowColor)

                        .clip(CircleShape)

                        .background(surfaceColor),

                    contentAlignment = Alignment.Center

                ) {

                    Icon(

                        imageVector = Icons.Default.Person,

                        contentDescription = "User Avatar",

                        tint = textColor,

                        modifier = Modifier.size(36.dp)

                    )

                }



                // Name & Subtitle

                Column(modifier = Modifier.weight(1f)) {

                    Text(

                        text = userFullName,

                        fontSize = 20.sp,

                        fontWeight = FontWeight.ExtraBold,

                        color = textColor,

                        maxLines = 1,

                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis

                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(

                        text = "Motorcycle Commuter",

                        fontSize = 12.sp,

                        fontFamily = FontFamily.Monospace,

                        color = mutedColor

                    )

                }

            }



            Spacer(modifier = Modifier.width(16.dp))



            // Edit Profile Button

            Box(

                modifier = Modifier

                    .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), spotColor = shadowColor)

                    .clip(RoundedCornerShape(20.dp))
                    .background(surfaceColor)
                    .clickable {
                        tempNameInput = userFullName
                        showEditProfileDialog = true 
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp),

                contentAlignment = Alignment.Center

            ) {

                Text(

                    text = "Edit Profile",

                    fontSize = 12.sp,

                    fontWeight = FontWeight.Bold,

                    color = textColor

                )

            }

        }
        
        // --- Edit Profile Dialog ---
        if (showEditProfileDialog) {
            AlertDialog(
                onDismissRequest = { if (!isSavingName) showEditProfileDialog = false },
                title = {
                    Text(
                        text = "Edit Profile",
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                },
                text = {
                    Column {
                        Text("Update your full name", color = mutedColor, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = tempNameInput,
                            onValueChange = { tempNameInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !isSavingName,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = insetColor,
                                unfocusedContainerColor = insetColor,
                                focusedBorderColor = primaryColor,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = textColor,
                                unfocusedTextColor = textColor
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        TextButton(
                            onClick = {
                                val currentUserEmail = FirebaseAuth.getInstance().currentUser?.email
                                if (currentUserEmail != null) {
                                    FirebaseAuth.getInstance().sendPasswordResetEmail(currentUserEmail)
                                    Toast.makeText(context, "Password reset email sent to $currentUserEmail", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Send Password Reset Email", color = textColor, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (tempNameInput.isNotBlank() && tempNameInput != userFullName) {
                                isSavingName = true
                                uid?.let { id ->
                                    coroutineScope.launch {
                                        val success = FirestoreManager.updateUserName(id, tempNameInput.trim())
                                        if (success) {
                                            userFullName = tempNameInput.trim()
                                            showEditProfileDialog = false
                                        }
                                        isSavingName = false
                                    }
                                }
                            } else {
                                showEditProfileDialog = false
                            }
                        },
                        enabled = !isSavingName && tempNameInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) {
                        if (isSavingName) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        } else {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showEditProfileDialog = false },
                        enabled = !isSavingName
                    ) {
                        Text("Cancel", color = mutedColor)
                    }
                },
                containerColor = backgroundColor
            )
        }



        Spacer(modifier = Modifier.height(24.dp))



        // --- Account Links Card Group ---

        Card(

            modifier = Modifier

                .fillMaxWidth()

                .shadow(elevation = 4.dp, shape = RoundedCornerShape(24.dp), spotColor = shadowColor),

            shape = RoundedCornerShape(24.dp),

            colors = CardDefaults.cardColors(containerColor = surfaceColor)

        ) {

            Column(modifier = Modifier.padding(vertical = 6.dp)) {

                ProfileMenuRow(

                    title = "Ride History",

                    subtitle = "$rideCount rides",

                    onClick = { isRideHistoryExpanded = !isRideHistoryExpanded },

                    isExpanded = isRideHistoryExpanded,

                    textColor = textColor,

                    mutedColor = mutedColor

                )

                AnimatedVisibility(visible = isRideHistoryExpanded) {

                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {

                        val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

                        ridesList.take(3).forEach { ride ->

                            val dateStr = dateFormat.format(Date(ride.startTime))

                            val distStr = String.format("%.1f", ride.distanceKm)

                            Text(text = "• $dateStr - $distStr km", fontSize = 13.sp, color = textColor)

                        }

                        if (ridesList.isEmpty()) Text(text = "No rides found.", fontSize = 13.sp, color = mutedColor)

                    }

                }



                HorizontalDivider(color = insetColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))



                ProfileMenuRow(

                    title = "Manage Shared Links",

                    subtitle = "$sharedLinksCount active",

                    onClick = { isSharedLinksExpanded = !isSharedLinksExpanded },

                    isExpanded = isSharedLinksExpanded,

                    textColor = textColor,

                    mutedColor = mutedColor

                )

                AnimatedVisibility(visible = isSharedLinksExpanded) {

                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {

                        sharedLinksList.take(3).forEach { linkMap ->

                            val tokenStr = linkMap["token"] as? String ?: "Unknown Token"

                            Text(text = "• ...${tokenStr.takeLast(8)}", fontSize = 13.sp, color = textColor, fontFamily = FontFamily.Monospace)

                        }

                        if (sharedLinksList.isEmpty()) Text(text = "No active links.", fontSize = 13.sp, color = mutedColor)

                    }

                }

            }

        }



        Spacer(modifier = Modifier.height(24.dp))



        // --- App Settings Section ---

        SectionLabel(text = "APP SETTINGS", color = mutedColor)

        Spacer(modifier = Modifier.height(12.dp))



        Card(

            modifier = Modifier

                .fillMaxWidth()

                .shadow(elevation = 4.dp, shape = RoundedCornerShape(24.dp), spotColor = shadowColor),

            shape = RoundedCornerShape(24.dp),

            colors = CardDefaults.cardColors(containerColor = surfaceColor)

        ) {

            Column(modifier = Modifier.padding(vertical = 6.dp)) {

                // Dark Mode Toggle Row

                ProfileToggleRow(

                    title = "Dark Mode",

                    subtitle = "Use deep obsidian UI theme",

                    checked = isDarkMode,

                    onCheckedChange = { onThemeChanged(it) },

                    textColor = textColor,

                    mutedColor = mutedColor,

                    primaryColor = primaryColor,

                    insetColor = insetColor,

                    backgroundColor = backgroundColor

                )



                HorizontalDivider(color = insetColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))



                // Notifications Toggle Row

                ProfileToggleRow(

                    title = "Notifications",

                    checked = notificationsEnabled,

                    onCheckedChange = { enabled ->

                        RideStateManager.setNotificationsEnabled(enabled)
                        prefs.edit().putBoolean("notifications_enabled", enabled).apply()

                        uid?.let { id ->

                            coroutineScope.launch {

                                FirestoreManager.updateUserPreferences(id, enabled, dpwhSharingEnabled)

                            }

                        }

                    },

                    textColor = textColor,

                    mutedColor = mutedColor,

                    primaryColor = primaryColor,

                    insetColor = insetColor,

                    backgroundColor = backgroundColor

                )



                HorizontalDivider(color = insetColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))



                // Permissions Info Row (live runtime check; tap to open App Settings)

                ProfileInfoRow(

                    title = "Permissions",

                    subtitle = "Location · Bluetooth · Alerts",

                    statusText = permissionState.second,

                    isGranted = permissionState.first,

                    textColor = textColor,

                    mutedColor = mutedColor,

                    primaryColor = primaryColor,

                    onClick = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    }

                )



                HorizontalDivider(color = insetColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))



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

                    },

                    textColor = textColor,

                    mutedColor = mutedColor,

                    primaryColor = primaryColor,

                    insetColor = insetColor,

                    backgroundColor = backgroundColor

                )

            }

        }



        Spacer(modifier = Modifier.height(32.dp))



        // --- Log Out Button ---

        Box(

            modifier = Modifier

                .fillMaxWidth()

                .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp), spotColor = shadowColor)

                .clip(RoundedCornerShape(20.dp))

                .background(surfaceColor)

                .clickable { onLogoutClick() }

                .padding(vertical = 16.dp),

            contentAlignment = Alignment.Center

        ) {

            Text(

                text = "Log Out",

                fontSize = 15.sp,

                fontWeight = FontWeight.Bold,

                color = Color(0xFFFF3B30)

            )

        }

    }

}



// --- Sub-Components ---



@Composable

fun ProfileMenuRow(

    title: String,

    subtitle: String,

    onClick: () -> Unit,

    isExpanded: Boolean = false,

    textColor: Color,

    mutedColor: Color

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

                color = textColor

            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(

                text = subtitle,

                fontSize = 12.sp,

                fontFamily = FontFamily.Monospace,

                color = mutedColor

            )

        }

        Icon(

            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,

            contentDescription = "Open",

            tint = mutedColor,

            modifier = Modifier

                .size(20.dp)

                .rotate(if (isExpanded) 90f else 0f)

        )

    }

}



@Composable

fun ProfileToggleRow(

    title: String,

    subtitle: String? = null,

    checked: Boolean,

    onCheckedChange: (Boolean) -> Unit,

    textColor: Color,

    mutedColor: Color,

    primaryColor: Color,

    insetColor: Color,

    backgroundColor: Color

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

                color = textColor

            )

            if (subtitle != null) {

                Spacer(modifier = Modifier.height(2.dp))

                Text(

                    text = subtitle,

                    fontSize = 11.5.sp,

                    fontFamily = FontFamily.Monospace,

                    color = mutedColor

                )

            }

        }

        Switch(

            checked = checked,

            onCheckedChange = onCheckedChange,

            colors = SwitchDefaults.colors(

                checkedThumbColor = backgroundColor,

                checkedTrackColor = primaryColor,

                uncheckedThumbColor = mutedColor,

                uncheckedTrackColor = insetColor,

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

    isGranted: Boolean,

    textColor: Color,

    mutedColor: Color,

    primaryColor: Color,

    onClick: (() -> Unit)? = null

) {

    Row(

        modifier = Modifier

            .fillMaxWidth()

            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)

            .padding(horizontal = 20.dp, vertical = 14.dp),

        horizontalArrangement = Arrangement.SpaceBetween,

        verticalAlignment = Alignment.CenterVertically

    ) {

        Column(modifier = Modifier.weight(1f)) {

            Text(

                text = title,

                fontSize = 14.5.sp,

                fontWeight = FontWeight.Bold,

                color = textColor

            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(

                text = subtitle,

                fontSize = 11.5.sp,

                fontFamily = FontFamily.Monospace,

                color = mutedColor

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

                    .background(if (isGranted) primaryColor else Color(0xFFFF3B30))

            )

            Text(

                text = statusText,

                fontSize = 12.sp,

                fontWeight = FontWeight.Bold,

                color = textColor

            )

        }

    }

}



@Composable

private fun SectionLabel(text: String, color: Color) {

    Text(

        text = text,

        fontSize = 10.5.sp,

        fontFamily = FontFamily.Monospace,

        fontWeight = FontWeight.Bold,

        letterSpacing = 1.2.sp,

        color = color

    )

}