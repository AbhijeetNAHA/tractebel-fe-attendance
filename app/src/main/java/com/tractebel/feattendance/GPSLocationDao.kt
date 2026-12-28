package com.tractebel.feattendance

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface GPSLocationDao {

    @Insert
    suspend fun insertLocation(
        location: GPSLocationEntity
    )

    @Query(
        """
        SELECT *
        FROM fe_gps_history
        WHERE attendanceId = :attendanceId
        ORDER BY timestamp ASC
        """
    )
    suspend fun getLocationsForAttendance(
        attendanceId: String
    ): List<GPSLocationEntity>

    @Query(
        """
        SELECT *
        FROM fe_gps_history
        WHERE attendanceId = :attendanceId
        ORDER BY timestamp DESC
        LIMIT 1
        """
    )
    suspend fun getLatestLocation(
        attendanceId: String
    ): GPSLocationEntity?

    @Query(
        """
        SELECT COUNT(*)
        FROM fe_gps_history
        WHERE attendanceId = :attendanceId
        """
    )
    suspend fun countLocations(
        attendanceId: String
    ): Int

    @Query(
        """
        SELECT *
        FROM fe_gps_history
        WHERE syncStatus = 'PENDING'
        ORDER BY timestamp ASC
        """
    )
    suspend fun getPendingLocations():
        List<GPSLocationEntity>

    @Query(
        """
        UPDATE fe_gps_history
        SET syncStatus = 'UPLOADED'
        WHERE id = :locationId
        """
    )
    suspend fun markUploaded(
        locationId: Long
    ): Int
}
