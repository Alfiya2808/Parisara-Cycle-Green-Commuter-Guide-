package com.parisara.cycle.ui.screen.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parisara.cycle.domain.model.DangerType
import com.parisara.cycle.domain.model.DangerZone
import com.parisara.cycle.domain.model.LatLng
import com.parisara.cycle.domain.model.PitStop
import com.parisara.cycle.domain.model.Ride
import com.parisara.cycle.domain.repository.BuddyRepository
import com.parisara.cycle.domain.repository.DangerZoneRepository
import com.parisara.cycle.domain.repository.PitStopRepository
import com.parisara.cycle.domain.repository.RideRepository
import com.parisara.cycle.domain.util.Co2Calculator
import com.parisara.cycle.domain.util.Distance
import com.parisara.cycle.location.LocationTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MapUiState(
    val center: LatLng = LatLng(13.0099, 76.1004), // Hassan, KA — tier-2 default
    val userLocation: LatLng? = null,
    val isTracking: Boolean = false,
    val routePoints: List<LatLng> = emptyList(),
    val distanceMeters: Double = 0.0,
    val co2Grams: Double = 0.0,
    val pitStops: List<PitStop> = emptyList(),
    val dangerZones: List<DangerZone> = emptyList(),
    val message: String? = null,
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val locationTracker: LocationTracker,
    private val rideRepository: RideRepository,
    private val pitStopRepository: PitStopRepository,
    private val dangerZoneRepository: DangerZoneRepository,
    private val buddyRepository: BuddyRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(MapUiState())
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    val pitStopsFlow = pitStopRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dangerZonesFlow = dangerZoneRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var trackingJob: Job? = null
    private var idleJob: Job? = null
    private var startedAt: Long = 0L

    fun hasLocationPermission(): Boolean = locationTracker.hasPermission()

    fun onPermissionGranted() {
        viewModelScope.launch {
            locationTracker.lastKnown()?.let { last ->
                _state.update { it.copy(userLocation = last, center = last) }
            }
        }
        startIdleStream()
    }

    private fun startIdleStream() {
        idleJob?.cancel()
        idleJob = viewModelScope.launch {
            locationTracker.stream(highAccuracy = false).collect { latLng ->
                _state.update { it.copy(userLocation = latLng) }
            }
        }
    }

    fun startRide() {
        if (_state.value.isTracking) return
        if (!locationTracker.hasPermission()) {
            _state.update { it.copy(message = "Grant location permission to start a ride") }
            return
        }
        idleJob?.cancel()
        startedAt = System.currentTimeMillis()
        _state.update {
            it.copy(
                isTracking = true,
                routePoints = emptyList(),
                distanceMeters = 0.0,
                co2Grams = 0.0,
                message = null,
            )
        }
        trackingJob = viewModelScope.launch {
            locationTracker.stream(highAccuracy = true).collect { latLng ->
                _state.update { current ->
                    val newRoute = current.routePoints + latLng
                    val distance = Distance.totalMeters(newRoute)
                    current.copy(
                        userLocation = latLng,
                        routePoints = newRoute,
                        distanceMeters = distance,
                        co2Grams = Co2Calculator.gramsSaved(distance),
                    )
                }
            }
        }
    }

    fun stopRide() {
        if (!_state.value.isTracking) return
        trackingJob?.cancel()
        trackingJob = null
        val current = _state.value
        viewModelScope.launch {
            if (current.distanceMeters > 25.0) { // ignore stationary jitter
                rideRepository.saveRide(
                    Ride(
                        startedAtMillis = startedAt,
                        endedAtMillis = System.currentTimeMillis(),
                        distanceMeters = current.distanceMeters,
                        co2SavedGrams = current.co2Grams,
                        routePoints = current.routePoints,
                    ),
                )
                _state.update { it.copy(message = "Ride saved · ${Co2Calculator.formatGrams(current.co2Grams)} saved") }
            } else {
                _state.update { it.copy(message = "Ride too short to save") }
            }
            _state.update { it.copy(isTracking = false) }
            startIdleStream()
        }
    }

    fun reportDangerZone(location: LatLng, type: DangerType, note: String) {
        viewModelScope.launch {
            dangerZoneRepository.report(location, type, note)
            _state.update { it.copy(message = "Danger zone pinned. Stay safe!") }
        }
    }

    fun publishBuddyLocation(displayName: String, destination: LatLng?) {
        val loc = _state.value.userLocation ?: return
        viewModelScope.launch {
            buddyRepository.publishLocation(displayName, loc, destination)
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    override fun onCleared() {
        trackingJob?.cancel()
        idleJob?.cancel()
    }
}
