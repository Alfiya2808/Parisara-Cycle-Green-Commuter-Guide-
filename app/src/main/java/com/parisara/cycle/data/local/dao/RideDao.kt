package com.parisara.cycle.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.parisara.cycle.data.local.entity.RideEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RideDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(ride: RideEntity): Long

    @Query("SELECT * FROM rides ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<RideEntity>>

    /**
     * Aggregated by year-month derived from startedAtMillis.
     * SQLite's strftime expects seconds since epoch.
     */
    @Query(
        """
        SELECT
          strftime('%Y-%m', datetime(startedAtMillis / 1000, 'unixepoch', 'localtime')) AS yearMonth,
          SUM(distanceMeters) AS totalDistanceMeters,
          SUM(co2SavedGrams)  AS totalCo2Grams,
          COUNT(*)            AS rides
        FROM rides
        GROUP BY yearMonth
        ORDER BY yearMonth DESC
        """
    )
    fun observeMonthlyStats(): Flow<List<MonthlyStatRow>>
}

data class MonthlyStatRow(
    val yearMonth: String,
    val totalDistanceMeters: Double,
    val totalCo2Grams: Double,
    val rides: Int,
)
