package com.pupspc.mapalubak.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.*
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import com.google.firebase.auth.FirebaseAuth
import com.pupspc.mapalubak.MainActivity
import com.pupspc.mapalubak.data.FirestoreManager
import com.pupspc.mapalubak.data.model.DetectionRecord
import com.pupspc.mapalubak.state.RideStateManager
import kotlinx.coroutines.*
import org.osmdroid.util.GeoPoint
import java.util.UUID

@SuppressLint("MissingPermission") // Permissions are handled by MainActivity
class RideTrackingService : Service() {

    private val CHANNEL_ID = "RideTrackingChannel"
    private val NOTIFICATION_ID = 1

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)
    private var timerJob: Job? = null

    // --- BLE Variables ---
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bluetoothGatt: BluetoothGatt? = null
    private var isScanning = false

    private val ESP32_NAME = "MapaLubak_Node"
    private val SERVICE_UUID = UUID.fromString("4fafc201-1fb5-459e-8fcc-c5c9c331914b")
    private val CHAR_UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26a8")

    override fun onCreate() {
        super.onCreate()

        // 1. Initialize GPS Engine
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                for (location in locationResult.locations) {
                    if (location.hasAccuracy() && location.accuracy <= 100.0f) {
                        val point = GeoPoint(location.latitude, location.longitude)
                        RideStateManager.addRoutePoint(point)
                    }
                }
            }
        }

        // 2. Initialize Bluetooth Engine
        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        val notification = buildNotification()
        startForeground(NOTIFICATION_ID, notification)

        RideStateManager.setRideActive(true)
        RideStateManager.resetRide()

        startTimer()
        startLocationUpdates()
        startBleScan() // Wake up the Bluetooth scanner

        return START_STICKY
    }

    // --- BLE Scanner Logic ---
    private fun startBleScan() {
        if (bluetoothAdapter == null || !bluetoothAdapter!!.isEnabled) return

        val scanner = bluetoothAdapter!!.bluetoothLeScanner
        if (scanner != null && !isScanning) {
            isScanning = true
            scanner.startScan(scanCallback)
            Log.d("BLE", "Scanning for MapaLubak ESP32...")
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            if (device.name == ESP32_NAME) {
                Log.d("BLE", "Found ESP32! Connecting...")

                // Stop scanning to save battery, then connect
                bluetoothAdapter?.bluetoothLeScanner?.stopScan(this)
                isScanning = false

                bluetoothGatt = device.connectGatt(this@RideTrackingService, false, gattCallback)
            }
        }
    }

    // --- BLE Connection & Listener Logic ---
    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.d("BLE", "Connected to GATT server.")
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.d("BLE", "Disconnected from GATT server. Restarting scan...")
                startBleScan() // Auto-reconnect if it drops
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val service = gatt.getService(SERVICE_UUID)
                val characteristic = service?.getCharacteristic(CHAR_UUID)

                if (characteristic != null) {
                    gatt.setCharacteristicNotification(characteristic, true)

                    // BULLETPROOF ANDROID 13+ DESCRIPTOR WRITING
                    val descriptor = characteristic.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"))
                    if (descriptor != null) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                        } else {
                            @Suppress("DEPRECATION")
                            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                            @Suppress("DEPRECATION")
                            gatt.writeDescriptor(descriptor)
                        }
                        Log.d("BLE", "Successfully subscribed to ESP32 notifications!")
                    } else {
                        Log.e("BLE", "Failed: CCCD Descriptor not found on ESP32!")
                    }
                }
            }
        }

        // REQUIRED FOR ANDROID 13+ (API 33+)
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            processPotholeHit(value)
        }

        // REQUIRED FOR ANDROID 12 AND BELOW
        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            characteristic.value?.let { processPotholeHit(it) }
        }

        // Centralized logic to handle the impact
        private fun processPotholeHit(value: ByteArray) {
            val message = String(value, Charsets.UTF_8).trim()
            Log.d("BLE", "Raw ESP32 Message Received: '$message'")

            // Using contains() bypasses ALL hidden C++ null terminator bugs
            if (message.contains("POTHOLE_HIT")) {
                Log.d("BLE", "✅ VALID IMPACT DETECTED! UPDATING UI & FIREBASE!")

                // 1. Instantly update the UI on the Main Thread
                CoroutineScope(Dispatchers.Main).launch {
                    RideStateManager.incrementBumpCount()
                }

                // 2. Grab current GPS and send to Cloud
                val currentLocation = RideStateManager.currentLocation.value
                val uid = FirebaseAuth.getInstance().currentUser?.uid

                if (uid != null) {
                    // Fallback to 0.0 if testing indoors without a GPS lock
                    val lat = currentLocation?.latitude ?: 0.0
                    val lon = currentLocation?.longitude ?: 0.0

                    val record = DetectionRecord(
                        userId = uid,
                        latitude = lat,
                        longitude = lon,
                        severity = "Severe",
                        timestamp = System.currentTimeMillis(),
                        roadName = if (lat == 0.0) "Indoor Test" else "Unknown"
                    )

                    // Launch in background so it doesn't freeze the listener
                    serviceScope.launch(Dispatchers.IO) {
                        val success = FirestoreManager.saveDetectionRecord(record)
                        if (success) {
                            Log.d("BLE", "✅ Pothole successfully saved to Firestore at $lat, $lon")
                        } else {
                            Log.e("BLE", "❌ Failed to save pothole to Firestore!")
                        }
                    }
                } else {
                    Log.e("BLE", "❌ Cannot save to Firestore: User is not logged in!")
                }
            }
        }
    }

    // --- Existing GPS & Service Logic ---
    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000)
            .setMinUpdateIntervalMillis(1000)
            .build()

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive) {
                delay(1000)
                RideStateManager.incrementDuration()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        fusedLocationClient.removeLocationUpdates(locationCallback)

        if (isScanning) {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
        }
        bluetoothGatt?.close()
        bluetoothGatt = null

        timerJob?.cancel()
        serviceJob.cancel()
        RideStateManager.setRideActive(false)
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun buildNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("MapaLubak")
            .setContentText("Tracking ride & scanning for hardware...")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Ride Tracking",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}