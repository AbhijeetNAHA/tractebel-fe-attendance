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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LocationTrackingService : Service() {

    companion object {

        const val ACTION_START =
            "com.tractebel.feattendance.START_TRACKING"

        const val ACTION_STOP =
            "com.tractebel.feattendance.STOP_TRACKING"

        private const val CHANNEL_ID =
            "fe_location_tracking"

        private const val NOTIFICATION_ID = 1001

        private const val GPS_INTERVAL = 30000L
    }

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(this)
    }

    private var tracking = false

    private var locationCallback: LocationCallback? = null

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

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
                startTracking()
            }

            ACTION_STOP -> {
                stopTracking()
            }
        }

        return START_NOT_STICKY
    }

    private fun startTracking() {

        if (tracking) return

        if (!hasLocationPermission()) {

            Log.e(
                "FE_GPS",
                "Location permission not granted"
            )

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

            Log.e(
                "FE_GPS",
                "Unable to start tracking",
                e
            )

            tracking = false
            stopSelf()
        }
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

                for (location in result.locations) {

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
            ).addOnFailureListener { exception ->

                Log.e(
                    "FE_GPS",
                    "Location updates failed",
                    exception
                )

                stopTracking()
            }

        } catch (e: SecurityException) {

            Log.e(
                "FE_GPS",
                "Location permission error",
                e
            )

            stopTracking()
        }
    }

    private fun saveLocation(location: Location) {

        try {

            val file = File(
                filesDir,
                "fe_gps_history.csv"
            )

            if (!file.exists()) {

                file.appendText(
                    "timestamp,latitude,longitude,accuracy,mock\n"
                )
            }

            val timestamp = SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
                Locale.US
            ).format(Date(location.time))

            val mockLocation =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    location.isMock
                } else {
                    @Suppress("DEPRECATION")
                    location.isFromMockProvider
                }

            val record =
                "$timestamp," +
                "${location.latitude}," +
                "${location.longitude}," +
                "${location.accuracy}," +
                "$mockLocation\n"

            file.appendText(record)

            Log.d(
                "FE_GPS",
                "Location saved locally"
            )

        } catch (e: Exception) {

            Log.e(
                "FE_GPS",
                "Unable to save GPS record",
                e
            )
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
                "GPS tracking during attendance"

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
            .setContentText(
                "GPS tracking is active during attendance"
            )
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
        tracking = false

        super.onDestroy()
    }
}