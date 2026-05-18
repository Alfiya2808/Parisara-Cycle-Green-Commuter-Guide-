package com.parisara.cycle.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.parisara.cycle.domain.model.LatLng
import com.parisara.cycle.domain.model.Ride

@Entity(tableName = "rides")
data class RideEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val distanceMeters: Double,
    val co2SavedGrams: Double,
    val routePoints: List<LatLng>,
)

fun RideEntity.toDomain(): Ride = Ride(
    id = id,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    distanceMeters = distanceMeters,
    co2SavedGrams = co2SavedGrams,
    routePoints = routePoints,
)

fun Ride.toEntity(): RideEntity = RideEntity(
    id = id,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    distanceMeters = distanceMeters,
    co2SavedGrams = co2SavedGrams,
    routePoints = routePoints,
)
