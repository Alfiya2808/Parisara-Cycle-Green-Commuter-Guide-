package com.parisara.cycle.domain.repository

import com.parisara.cycle.domain.model.Buddy
import com.parisara.cycle.domain.model.LatLng
import kotlinx.coroutines.flow.Flow

interface BuddyRepository {
    suspend fun ensureSignedIn(): String
    suspend fun publishLocation(displayName: String, location: LatLng, destination: LatLng?)
    suspend fun stopSharing()
    fun observeNearbyBuddies(center: LatLng, radiusMeters: Double): Flow<List<Buddy>>
}
