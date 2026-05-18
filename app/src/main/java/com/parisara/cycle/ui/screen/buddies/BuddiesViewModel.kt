package com.parisara.cycle.ui.screen.buddies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parisara.cycle.domain.model.Buddy
import com.parisara.cycle.domain.model.LatLng
import com.parisara.cycle.domain.repository.BuddyRepository
import com.parisara.cycle.location.LocationTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BuddiesUiState(
    val sharing: Boolean = false,
    val displayName: String = "",
    val center: LatLng? = null,
    val nearby: List<Buddy> = emptyList(),
    val message: String? = null,
)

@HiltViewModel
class BuddiesViewModel @Inject constructor(
    private val buddyRepository: BuddyRepository,
    private val locationTracker: LocationTracker,
) : ViewModel() {

    private val _state = MutableStateFlow(BuddiesUiState())
    val state: StateFlow<BuddiesUiState> = _state.asStateFlow()

    private var publishJob: Job? = null
    private var observeJob: Job? = null

    fun setName(name: String) {
        _state.update { it.copy(displayName = name) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun startSharing() {
        if (_state.value.sharing) return
        val name = _state.value.displayName.ifBlank { "Cyclist" }

        publishJob?.cancel()
        publishJob = viewModelScope.launch {
            buddyRepository.ensureSignedIn()
            locationTracker.stream(highAccuracy = false, intervalMs = 15_000L)
                .collect { latLng ->
                    _state.update { it.copy(center = latLng) }
                    buddyRepository.publishLocation(name, latLng, destination = null)
                }
        }

        // Key the listener restart on the *centre* alone — using the whole
        // _state flow would re-subscribe Firestore every time `nearby` updates
        // (which is itself caused by this listener), causing a thrash loop.
        val nearbyFlow = _state
            .map { it.center }
            .distinctUntilChanged()
            .flatMapLatest { c ->
                if (c == null) flowOf(emptyList())
                else buddyRepository.observeNearbyBuddies(c, radiusMeters = 5_000.0)
            }

        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            nearbyFlow.collect { list -> _state.update { it.copy(nearby = list) } }
        }

        _state.update { it.copy(sharing = true, message = "Sharing your location with cyclists nearby") }
    }

    fun stopSharing() {
        publishJob?.cancel()
        publishJob = null
        observeJob?.cancel()
        observeJob = null
        viewModelScope.launch {
            buddyRepository.stopSharing()
        }
        _state.update { it.copy(sharing = false, nearby = emptyList(), message = "Stopped sharing your location") }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    override fun onCleared() {
        publishJob?.cancel()
        observeJob?.cancel()
    }
}
