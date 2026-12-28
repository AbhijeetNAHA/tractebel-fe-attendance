package com.tractebel.feattendance

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "fe_attendance"
)
data class AttendanceEntity(

    @PrimaryKey
    val attendanceId: String,

    val projectCode: String,

    val feName: String,

    val checkInTime: Long,

    val checkInSelfiePath: String,

    val checkOutTime: Long? = null,

    val checkOutSelfiePath: String? = null,

    val attendanceStatus: String = "ACTIVE",

    val syncStatus: String = "PENDING"

)