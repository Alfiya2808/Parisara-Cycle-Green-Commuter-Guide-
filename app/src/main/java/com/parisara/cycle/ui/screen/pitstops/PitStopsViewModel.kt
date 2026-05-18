package com.parisara.cycle.ui.screen.pitstops

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parisara.cycle.domain.model.LatLng
import com.parisara.cycle.domain.model.PitStop
import com.parisara.cycle.domain.model.PitStopType
import com.parisara.cycle.domain.repository.PitStopRepository
import com.parisara.cycle.location.LocationTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class PitStopsViewModel @Inject constructor(
    private val pitStopRepository: PitStopRepository,
    private val locationTracker: LocationTracker,
) : ViewModel() {

    val stops: StateFlow<List<PitStop>> =
        pitStopRepository.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _filter = MutableStateFlow<PitStopType?>(null)
    val filter: StateFlow<PitStopType?> = _filter.asStateFlow()

    fun setFilter(type: PitStopType?) = _filter.update { type }

    fun add(name: String, type: PitStopType, note: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val location = locationTracker.lastKnown() ?: LatLng(13.0099, 76.1004)
            pitStopRepository.add(
                PitStop(
                    id = UUID.randomUUID().toString(),
                    name = name.trim(),
                    type = type,
                    location = location,
                    note = note.trim(),
                ),
            )
        }
    }
}
