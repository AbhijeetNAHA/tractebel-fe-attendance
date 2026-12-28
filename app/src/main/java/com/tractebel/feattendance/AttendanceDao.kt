package com.tractebel.feattendance

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface AttendanceDao {

    // CREATE CHECK-IN RECORD

    @Insert
    suspend fun insertAttendance(
        attendance: AttendanceEntity
    )

    // GET ACTIVE ATTENDANCE

    @Query(
        """
        SELECT *
        FROM fe_attendance
        WHERE attendanceStatus = 'ACTIVE'
        ORDER BY checkInTime DESC
        LIMIT 1
        """
    )
    suspend fun getActiveAttendance(): AttendanceEntity?

    // GET ATTENDANCE BY ID

    @Query(
        """
        SELECT *
        FROM fe_attendance
        WHERE attendanceId = :attendanceId
        LIMIT 1
        """
    )
    suspend fun getAttendanceById(
        attendanceId: String
    ): AttendanceEntity?

    // GET ALL ATTENDANCE RECORDS

    @Query(
        """
        SELECT *
        FROM fe_attendance
        ORDER BY checkInTime DESC
        """
    )
    suspend fun getAllAttendance(): List<AttendanceEntity>

    // COMPLETE CHECK-OUT

    @Query(
        """
        UPDATE fe_attendance

        SET
            checkOutTime = :checkOutTime,
            checkOutSelfiePath = :selfiePath,
            attendanceStatus = 'COMPLETED'

        WHERE
            attendanceId = :attendanceId
            AND attendanceStatus = 'ACTIVE'
        """
    )
    suspend fun completeAttendance(
        attendanceId: String,
        checkOutTime: Long,
        selfiePath: String
    ): Int

    // GET RECORDS PENDING SYNCHRONIZATION

    @Query(
        """
        SELECT *
        FROM fe_attendance
        WHERE syncStatus = 'PENDING'
        ORDER BY checkInTime ASC
        """
    )
    suspend fun getPendingAttendance(): List<AttendanceEntity>

    // UPDATE SYNCHRONIZATION STATUS

    @Query(
        """
        UPDATE fe_attendance
        SET syncStatus = :status
        WHERE attendanceId = :attendanceId
        """
    )
    suspend fun updateSyncStatus(
        attendanceId: String,
        status: String
    ): Int
}