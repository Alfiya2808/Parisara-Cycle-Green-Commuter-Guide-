package com.parisara.cycle.domain.model

data class Buddy(
    val userId: String,
    val displayName: String,
    val location: LatLng,
    val destination: LatLng?,
    val updatedAtMillis: Long,
)
