package com.tractebel.feattendance

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log

import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

import java.io.File

class LocationTrackingService : Service() {

    companion object {

        const val ACTION_START =
            "com.tractebel.feattendance.START_TRACKING"

        const val ACTION_STOP =
            "com.tractebel.feattendance.STOP_TRACKING"

        const val EXTRA_ATTENDANCE_ID = "attendance_id"

        private const val CHANNEL_ID = "fe_location_tracking"

        private const val NOTIFICATION_ID = 1001

        // 30 seconds for testing.
        // Restore to 600000L for 10-minute production testing.
        private const val GPS_INTERVAL = 30000L
    }

    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO
    )

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(this)
    }

    private val database by lazy {
        AttendanceDatabase.getDatabase(this)
    }

    private var attendanceId: String? = null

    private var tracking = false

    private var locationCallback: LocationCallback? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            ACTION_START -> {

                val requestedId = intent.getStringExtra(
                    EXTRA_ATTENDANCE_ID
                )

                if (requestedId.isNullOrBlank()) {

                    Log.e(
                        "FE_GPS",
                        "Missing attendance ID"
                    )

                    if (!tracking) stopSelf()

                } else if (tracking) {

                    if (attendanceId != requestedId) {
                        Log.e(
                            "FE_GPS",
                            "Another attendance session is active"
                        )
                    }

                } else {

                    attendanceId = requestedId
                    startTracking()
                }
            }

            ACTION_STOP -> {
                stopTracking()
            }
        }

        return START_NOT_STICKY
    }

    private fun hasLocationPermission(): Boolean {

        val fine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fine || coarse
    }

    private fun startTracking() {

        if (tracking) return

        if (!hasLocationPermission()) {

            Log.e("FE_GPS", "Location permission missing")

            stopSelf()
            return
        }

        try {

            val notification = createNotification()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )

            } else {

                startForeground(
                    NOTIFICATION_ID,
                    notification
                )
            }

            tracking = true

            requestLocationUpdates()

        } catch (e: Exception) {

            Log.e("FE_GPS", "GPS start failed", e)

            tracking = false
            stopSelf()
        }
    }

    private fun requestLocationUpdates() {

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            GPS_INTERVAL
        )
            .setMinUpdateIntervalMillis(GPS_INTERVAL)
            .build()

        val callback = object : LocationCallback() {

            override fun onLocationResult(
                result: LocationResult
            ) {

                result.locations.forEach { location ->

                    saveLocation(location)
                }
            }
        }

        locationCallback = callback

        try {

            if (!hasLocationPermission()) {
                stopTracking()
                return
            }

            fusedLocationClient.requestLocationUpdates(
                request,
                callback,
                Looper.getMainLooper()
            ).addOnFailureListener { error ->

                Log.e(
                    "FE_GPS",
                    "Location updates failed",
                    error
                )

                stopTracking()
            }

        } catch (e: SecurityException) {

            Log.e("FE_GPS", "Permission error", e)

            stopTracking()
        }
    }

    private fun saveLocation(location: Location) {

        val sessionId = attendanceId ?: return

        val mock = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        ) {
            location.isMock
        } else {
            @Suppress("DEPRECATION")
            location.isFromMockProvider
        }

        val record = GPSLocationEntity(
            attendanceId = sessionId,
            timestamp = location.time,
            latitude = location.latitude,
            longitude = location.longitude,
            accuracy = location.accuracy,
            isMockLocation = mock
        )

        serviceScope.launch {

            try {

                database.gpsLocationDao()
                    .insertLocation(record)

                Log.d(
                    "FE_GPS",
                    "GPS saved for attendance $sessionId"
                )

            } catch (e: Exception) {

                Log.e(
                    "FE_GPS",
                    "Unable to save GPS in Room",
                    e
                )
            }
        }
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "FE GPS Tracking",
                NotificationManager.IMPORTANCE_LOW
            )

            channel.description =
                "Location tracking during attendance"

            val manager = getSystemService(
                NotificationManager::class.java
            )

            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {

        return NotificationCompat.Builder(
            this,
            CHANNEL_ID
        )
            .setContentTitle("TRACTEBEL FE Attendance")
            .setContentText("GPS tracking is active")
            .setSmallIcon(
                android.R.drawable.ic_menu_mylocation
            )
            .setOngoing(true)
            .setPriority(
                NotificationCompat.PRIORITY_LOW
            )
            .build()
    }

    private fun stopTracking() {

        tracking = false

        locationCallback?.let { callback ->

            fusedLocationClient.removeLocationUpdates(
                callback
            )
        }

        locationCallback = null
        attendanceId = null

        stopForeground(STOP_FOREGROUND_REMOVE)

        stopSelf()
    }

    override fun onDestroy() {

        locationCallback?.let { callback ->

            fusedLocationClient.removeLocationUpdates(
                callback
            )
        }

        locationCallback = null

        serviceScope.cancel()

        super.onDestroy()
    }
}