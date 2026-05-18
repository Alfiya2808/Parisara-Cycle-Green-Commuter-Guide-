package com.parisara.cycle.domain.model

data class Ride(
    val id: Long = 0L,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val distanceMeters: Double,
    val co2SavedGrams: Double,
    val routePoints: List<LatLng> = emptyList(),
)

data class LatLng(val lat: Double, val lng: Double)
