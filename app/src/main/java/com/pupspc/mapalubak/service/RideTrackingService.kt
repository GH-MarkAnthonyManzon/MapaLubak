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

@SuppressLint("MissingPermission")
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
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                for (location in locationResult.locations) {
                    if (location.hasAccuracy() && location.accuracy <= 100.0f) {
                        RideStateManager.addRoutePoint(GeoPoint(location.latitude, location.longitude))
                    }
                }
            }
        }
        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        if (action == "ACTION_START_RIDE" || action == "ACTION_CONNECT_ESP") {
            createNotificationChannel()
            startForeground(NOTIFICATION_ID, buildNotification())
        }

        when (action) {
            "ACTION_START_RIDE" -> {
                RideStateManager.setRideActive(true)
                RideStateManager.resetRide()
                startTimer()
                startLocationUpdates()
            }
            "ACTION_STOP_RIDE" -> {
                RideStateManager.setRideActive(false)
                timerJob?.cancel()
                fusedLocationClient.removeLocationUpdates(locationCallback)
                checkToStopService()
            }
            "ACTION_CONNECT_ESP" -> {
                RideStateManager.setSensorActive(true)
                startBleScan()
            }
            "ACTION_DISCONNECT_ESP" -> {
                RideStateManager.setSensorActive(false)
                disconnectBle()
                checkToStopService()
            }
        }
        return START_STICKY
    }

    private fun checkToStopService() {
        if (!RideStateManager.isRideActive.value && !RideStateManager.isSensorActive.value) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun startBleScan() {
        if (bluetoothAdapter == null || !bluetoothAdapter!!.isEnabled) return
        val scanner = bluetoothAdapter!!.bluetoothLeScanner
        if (scanner != null && !isScanning) {
            isScanning = true
            scanner.startScan(scanCallback)
            Log.d("BLE", "Scanning for MapaLubak ESP32...")
        }
    }

    private fun disconnectBle() {
        if (isScanning) {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
            isScanning = false
        }
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
        RideStateManager.setDeviceConnected(false)
        Log.d("BLE", "BLE Disconnected by user switch.")
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            if (device.name == ESP32_NAME) {
                bluetoothAdapter?.bluetoothLeScanner?.stopScan(this)
                isScanning = false
                bluetoothGatt = device.connectGatt(this@RideTrackingService, false, gattCallback)
            }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                RideStateManager.setDeviceConnected(true)
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                RideStateManager.setDeviceConnected(false)
                if (RideStateManager.isSensorActive.value) {
                    startBleScan()
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val characteristic = gatt.getService(SERVICE_UUID)?.getCharacteristic(CHAR_UUID)
                if (characteristic != null) {
                    gatt.setCharacteristicNotification(characteristic, true)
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
                    }
                }
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            processPotholeHit(value)
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            characteristic.value?.let { processPotholeHit(it) }
        }

        private fun processPotholeHit(value: ByteArray) {
            val message = String(value, Charsets.UTF_8).trim()

            // Check if the message contains either of our new specific triggers
            if (message.contains("SEVERE_HIT") || message.contains("MODERATE_HIT")) {

                // Determine the exact severity based on what the ESP32 sent
                val hazardSeverity = if (message.contains("SEVERE_HIT")) "Severe" else "Moderate"

                CoroutineScope(Dispatchers.Main).launch { RideStateManager.incrementBumpCount() }

                val currentLocation = RideStateManager.currentLocation.value
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                if (uid != null) {
                    val lat = currentLocation?.latitude ?: 0.0
                    val lon = currentLocation?.longitude ?: 0.0
                    val record = DetectionRecord(
                        userId = uid, latitude = lat, longitude = lon,
                        severity = hazardSeverity, // Dynamically applied here
                        timestamp = System.currentTimeMillis(),
                        roadName = if (lat == 0.0) "Indoor Test" else "Unknown"
                    )
                    serviceScope.launch(Dispatchers.IO) { FirestoreManager.saveDetectionRecord(record) }
                }
            }
        }
    }

    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000).setMinUpdateIntervalMillis(1000).build()
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive) { delay(1000); RideStateManager.incrementDuration() }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        fusedLocationClient.removeLocationUpdates(locationCallback)
        disconnectBle()
        timerJob?.cancel()
        serviceJob.cancel()
        RideStateManager.setRideActive(false)
        RideStateManager.setSensorActive(false)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP }
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("MapaLubak").setContentText("Tracking in background...")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentIntent(pendingIntent).setOngoing(true).build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Ride Tracking", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }
}