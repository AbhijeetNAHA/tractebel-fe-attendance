package com.tractebel.feattendance

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AttendanceEntity::class,
        GPSLocationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AttendanceDatabase : RoomDatabase() {

    abstract fun attendanceDao(): AttendanceDao

    abstract fun gpsLocationDao(): GPSLocationDao

    companion object {

        @Volatile
        private var INSTANCE: AttendanceDatabase? = null

        fun getDatabase(
            context: Context
        ): AttendanceDatabase {

            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AttendanceDatabase::class.java,
                    "fe_attendance_database"
                ).build()

                INSTANCE = instance

                instance
            }
        }
    }
}