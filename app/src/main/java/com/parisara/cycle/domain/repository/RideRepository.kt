package com.parisara.cycle.domain.repository

import com.parisara.cycle.domain.model.MonthlyStat
import com.parisara.cycle.domain.model.Ride
import kotlinx.coroutines.flow.Flow

interface RideRepository {
    suspend fun saveRide(ride: Ride): Long
    fun observeRides(): Flow<List<Ride>>
    fun observeMonthlyStats(): Flow<List<MonthlyStat>>
    fun observeCurrentMonth(): Flow<MonthlyStat>
}
