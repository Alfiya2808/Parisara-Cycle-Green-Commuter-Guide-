package com.parisara.cycle.data.repository

import com.parisara.cycle.data.remote.firebaseAuthOrNull
import com.parisara.cycle.data.remote.firestoreOrNull
import com.parisara.cycle.domain.model.DangerType
import com.parisara.cycle.domain.model.DangerZone
import com.parisara.cycle.domain.model.LatLng
import com.parisara.cycle.domain.repository.DangerZoneRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

private const val COLLECTION = "danger_zones"

@Singleton
class DangerZoneRepositoryImpl @Inject constructor() : DangerZoneRepository {

    /** Local-only fallback so the feature works even before Firebase is wired up. */
    private val localCache = MutableStateFlow<List<DangerZone>>(emptyList())

    override suspend fun report(location: LatLng, type: DangerType, note: String) {
        val zone = DangerZone(
            id = UUID.randomUUID().toString(),
            location = location,
            type = type,
            note = note,
            reportedBy = firebaseAuthOrNull()?.currentUser?.uid ?: "demo-user",
            reportedAtMillis = System.currentTimeMillis(),
        )
        localCache.value = localCache.value + zone

        val db = firestoreOrNull() ?: return
        val data = hashMapOf(
            "id" to zone.id,
            "lat" to zone.location.lat,
            "lng" to zone.location.lng,
            "type" to zone.type.name,
            "note" to zone.note,
            "reportedBy" to zone.reportedBy,
            "reportedAt" to zone.reportedAtMillis,
        )
        db.collection(COLLECTION).document(zone.id).set(data).await()
    }

    override fun observeAll(): Flow<List<DangerZone>> {
        val db = firestoreOrNull() ?: return localCache
        val remote: Flow<List<DangerZone>> = callbackFlow {
            val reg = db.collection(COLLECTION).addSnapshotListener { snap, _ ->
                val zones = snap?.documents?.mapNotNull { doc ->
                    val lat = doc.getDouble("lat") ?: return@mapNotNull null
                    val lng = doc.getDouble("lng") ?: return@mapNotNull null
                    DangerZone(
                        id = doc.getString("id") ?: doc.id,
                        location = LatLng(lat, lng),
                        type = runCatching {
                            DangerType.valueOf(doc.getString("type") ?: "OTHER")
                        }.getOrDefault(DangerType.OTHER),
                        note = doc.getString("note") ?: "",
                        reportedBy = doc.getString("reportedBy") ?: "",
                        reportedAtMillis = doc.getLong("reportedAt") ?: 0L,
                    )
                }.orEmpty()
                trySend(zones)
            }
            awaitClose { reg.remove() }
        }
        // Merge remote with local-only entries (in case remote write hasn't echoed yet).
        return combine(remote, localCache) { r, l ->
            (r + l).distinctBy { it.id }
        }
    }

    @Suppress("unused")
    private fun emptyFlow(): Flow<List<DangerZone>> = flowOf(emptyList())
}
