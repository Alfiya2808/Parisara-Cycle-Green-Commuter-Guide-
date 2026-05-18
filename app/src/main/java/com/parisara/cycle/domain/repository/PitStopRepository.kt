package com.parisara.cycle.domain.repository

import com.parisara.cycle.domain.model.PitStop
import kotlinx.coroutines.flow.Flow

interface PitStopRepository {
    fun observeAll(): Flow<List<PitStop>>
    suspend fun add(stop: PitStop)
}
