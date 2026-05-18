package com.parisara.cycle.ui.screen.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parisara.cycle.domain.model.MonthlyStat
import com.parisara.cycle.domain.model.Ride
import com.parisara.cycle.domain.repository.RideRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class StatsViewModel @Inject constructor(
    rideRepository: RideRepository,
) : ViewModel() {

    val monthly: StateFlow<List<MonthlyStat>> =
        rideRepository.observeMonthlyStats()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val current: StateFlow<MonthlyStat> =
        rideRepository.observeCurrentMonth()
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                MonthlyStat("", 0.0, 0.0, 0),
            )

    val rides: StateFlow<List<Ride>> =
        rideRepository.observeRides()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
