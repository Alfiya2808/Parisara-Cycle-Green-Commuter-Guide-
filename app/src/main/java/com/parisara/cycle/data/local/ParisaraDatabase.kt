package com.parisara.cycle.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.parisara.cycle.data.local.dao.RideDao
import com.parisara.cycle.data.local.entity.RideEntity

@Database(
    entities = [RideEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class ParisaraDatabase : RoomDatabase() {
    abstract fun rideDao(): RideDao
}
