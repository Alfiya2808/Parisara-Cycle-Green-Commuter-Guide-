package com.parisara.cycle.data.repository

import com.parisara.cycle.data.remote.firestoreOrNull
import com.parisara.cycle.domain.model.LatLng
import com.parisara.cycle.domain.model.PitStop
import com.parisara.cycle.domain.model.PitStopType
import com.parisara.cycle.domain.repository.PitStopRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await

private const val COLLECTION = "pit_stops"

@Singleton
class PitStopRepositoryImpl @Inject constructor() : PitStopRepository {

    /**
     * Seeded with a few well-known pit-stops so the screen has content even
     * without any community contributions yet.
     */
    private val seed = listOf(
        PitStop(
            id = "seed-1",
            name = "Sharma Cycle Repair",
            type = PitStopType.REPAIR_SHOP,
            location = LatLng(13.0099, 76.1004),
            note = "Open 8am-8pm. Tube punctures, brake servicing.",
        ),
        PitStop(
            id = "seed-2",
            name = "Panchayat Water Tap",
            type = PitStopType.WATER_POINT,
            location = LatLng(13.0091, 76.0980),
            note = "Free clean drinking water.",
        ),
        PitStop(
            id = "seed-3",
            name = "Banyan Tree Rest Spot",
            type = PitStopType.REST_AREA,
            location = LatLng(13.0073, 76.0969),
            note = "Shaded benches, popular with morning cyclists.",
        ),
    )

    private val local = MutableStateFlow(seed)

    override fun observeAll(): Flow<List<PitStop>> {
        val db = firestoreOrNull() ?: return local
        val remote: Flow<List<PitStop>> = callbackFlow {
            val reg = db.collection(COLLECTION).addSnapshotListener { snap, _ ->
                val stops = snap?.documents?.mapNotNull { doc ->
                    val lat = doc.getDouble("lat") ?: return@mapNotNull null
                    val lng = doc.getDouble("lng") ?: return@mapNotNull null
                    PitStop(
                        id = doc.id,
                        name = doc.getString("name") ?: "Pit-Stop",
                        type = runCatching {
                            PitStopType.valueOf(doc.getString("type") ?: "REST_AREA")
                        }.getOrDefault(PitStopType.REST_AREA),
                        location = LatLng(lat, lng),
                        note = doc.getString("note") ?: "",
                    )
                }.orEmpty()
                trySend(stops)
            }
            awaitClose { reg.remove() }
        }
        return combine(local, remote) { l, r -> (l + r).distinctBy { it.id } }
    }

    override suspend fun add(stop: PitStop) {
        local.value = local.value + stop
        val db = firestoreOrNull() ?: return
        val data = hashMapOf(
            "name" to stop.name,
            "type" to stop.type.name,
            "lat" to stop.location.lat,
            "lng" to stop.location.lng,
            "note" to stop.note,
        )
        db.collection(COLLECTION).document(stop.id).set(data).await()
    }
}
