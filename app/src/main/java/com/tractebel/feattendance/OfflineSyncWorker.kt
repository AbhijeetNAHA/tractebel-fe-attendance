package com.tractebel.feattendance

import android.content.Context
import android.util.Log

import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OfflineSyncWorker(
    context: Context,
    parameters: WorkerParameters
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {

        return withContext(Dispatchers.IO) {

            try {

                val database =
                    AttendanceDatabase.getDatabase(
                        applicationContext
                    )

                val pendingAttendance =
                    database.attendanceDao()
                        .getPendingAttendance()

                val pendingGPS =
                    database.gpsLocationDao()
                        .getPendingLocations()

                Log.d(
                    "FE_SYNC",
                    "Pending attendance: ${pendingAttendance.size}"
                )

                Log.d(
                    "FE_SYNC",
                    "Pending GPS: ${pendingGPS.size}"
                )

                // Secure backend integration pending.
                // No upload is performed yet.
                // All records remain PENDING.

                Log.i(
                    "FE_SYNC",
                    "Offline queue inspected. " +
                    "Cloud upload not configured."
                )

                Result.success()

            } catch (e: Exception) {

                Log.e(
                    "FE_SYNC",
                    "Queue inspection failed",
                    e
                )

                Result.retry()
            }
        }
    }
}