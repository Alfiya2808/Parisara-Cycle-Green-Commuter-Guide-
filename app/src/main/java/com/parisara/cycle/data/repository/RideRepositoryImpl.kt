package com.parisara.cycle.data.repository

import com.parisara.cycle.data.local.dao.RideDao
import com.parisara.cycle.data.local.entity.toDomain
import com.parisara.cycle.data.local.entity.toEntity
import com.parisara.cycle.domain.model.MonthlyStat
import com.parisara.cycle.domain.model.Ride
import com.parisara.cycle.domain.repository.RideRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RideRepositoryImpl @Inject constructor(
    private val rideDao: RideDao,
) : RideRepository {

    override suspend fun saveRide(ride: Ride): Long = rideDao.insert(ride.toEntity())

    override fun observeRides(): Flow<List<Ride>> =
        rideDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeMonthlyStats(): Flow<List<MonthlyStat>> =
        rideDao.observeMonthlyStats().map { rows ->
            rows.map {
                MonthlyStat(
                    yearMonth = it.yearMonth,
                    totalDistanceMeters = it.totalDistanceMeters,
                    totalCo2Grams = it.totalCo2Grams,
                    rides = it.rides,
                )
            }
        }

    override fun observeCurrentMonth(): Flow<MonthlyStat> {
        val current = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        return observeMonthlyStats().map { list ->
            list.firstOrNull { it.yearMonth == current }
                ?: MonthlyStat(current, 0.0, 0.0, 0)
        }
    }
}
