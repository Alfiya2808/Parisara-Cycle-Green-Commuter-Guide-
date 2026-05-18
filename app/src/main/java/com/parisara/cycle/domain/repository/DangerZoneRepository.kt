package com.parisara.cycle.domain.repository

import com.parisara.cycle.domain.model.DangerType
import com.parisara.cycle.domain.model.DangerZone
import com.parisara.cycle.domain.model.LatLng
import kotlinx.coroutines.flow.Flow

interface DangerZoneRepository {
    suspend fun report(location: LatLng, type: DangerType, note: String)
    fun observeAll(): Flow<List<DangerZone>>
}
