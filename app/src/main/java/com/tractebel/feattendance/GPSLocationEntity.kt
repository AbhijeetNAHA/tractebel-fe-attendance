package com.tractebel.feattendance

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "fe_gps_history",
    indices = [
        Index(value = ["attendanceId"])
    ]
)
data class GPSLocationEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val attendanceId: String,

    val timestamp: Long,

    val latitude: Double,

    val longitude: Double,

    val accuracy: Float,

    val isMockLocation: Boolean,

    val syncStatus: String = "PENDING"
)