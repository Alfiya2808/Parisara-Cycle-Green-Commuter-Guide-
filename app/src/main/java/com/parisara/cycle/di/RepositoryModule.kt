package com.parisara.cycle.di

import com.parisara.cycle.data.repository.BuddyRepositoryImpl
import com.parisara.cycle.data.repository.DangerZoneRepositoryImpl
import com.parisara.cycle.data.repository.PitStopRepositoryImpl
import com.parisara.cycle.data.repository.RideRepositoryImpl
import com.parisara.cycle.domain.repository.BuddyRepository
import com.parisara.cycle.domain.repository.DangerZoneRepository
import com.parisara.cycle.domain.repository.PitStopRepository
import com.parisara.cycle.domain.repository.RideRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindRideRepository(impl: RideRepositoryImpl): RideRepository

    @Binds
    @Singleton
    abstract fun bindBuddyRepository(impl: BuddyRepositoryImpl): BuddyRepository

    @Binds
    @Singleton
    abstract fun bindDangerZoneRepository(impl: DangerZoneRepositoryImpl): DangerZoneRepository

    @Binds
    @Singleton
    abstract fun bindPitStopRepository(impl: PitStopRepositoryImpl): PitStopRepository
}
