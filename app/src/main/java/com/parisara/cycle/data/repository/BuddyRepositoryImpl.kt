package com.parisara.cycle.data.repository

import com.google.firebase.firestore.SetOptions
import com.parisara.cycle.data.remote.firebaseAuthOrNull
import com.parisara.cycle.data.remote.firestoreOrNull
import com.parisara.cycle.domain.model.Buddy
import com.parisara.cycle.domain.model.LatLng
import com.parisara.cycle.domain.repository.BuddyRepository
import com.parisara.cycle.domain.util.Distance
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

private const val COLLECTION = "buddies"

@Singleton
class BuddyRepositoryImpl @Inject constructor() : BuddyRepository {

    override suspend fun ensureSignedIn(): String {
        val auth = firebaseAuthOrNull() ?: return "demo-user"
        val user = auth.currentUser ?: auth.signInAnonymously().await().user
        return user?.uid ?: "demo-user"
    }

    override suspend fun publishLocation(
        displayName: String,
        location: LatLng,
        destination: LatLng?,
    ) {
        val db = firestoreOrNull() ?: return
        val uid = ensureSignedIn()
        val data = hashMapOf(
            "uid" to uid,
            "displayName" to displayName,
            "lat" to location.lat,
            "lng" to location.lng,
            "destLat" to destination?.lat,
            "destLng" to destination?.lng,
            "updatedAt" to System.currentTimeMillis(),
        )
        db.collection(COLLECTION).document(uid).set(data, SetOptions.merge()).await()
    }

    override suspend fun stopSharing() {
        val db = firestoreOrNull() ?: return
        val uid = firebaseAuthOrNull()?.currentUser?.uid ?: return
        db.collection(COLLECTION).document(uid).delete().await()
    }

    override fun observeNearbyBuddies(
        center: LatLng,
        radiusMeters: Double,
    ): Flow<List<Buddy>> {
        val db = firestoreOrNull() ?: return flowOf(emptyList())
        val selfUid = firebaseAuthOrNull()?.currentUser?.uid
        return callbackFlow {
            val reg = db.collection(COLLECTION).addSnapshotListener { snap, _ ->
                if (snap == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val buddies = snap.documents.mapNotNull { doc ->
                    val uid = doc.getString("uid") ?: return@mapNotNull null
                    if (uid == selfUid) return@mapNotNull null
                    val lat = doc.getDouble("lat") ?: return@mapNotNull null
                    val lng = doc.getDouble("lng") ?: return@mapNotNull null
                    val destLat = doc.getDouble("destLat")
                    val destLng = doc.getDouble("destLng")
                    Buddy(
                        userId = uid,
                        displayName = doc.getString("displayName") ?: "Cyclist",
                        location = LatLng(lat, lng),
                        destination = if (destLat != null && destLng != null)
                            LatLng(destLat, destLng) else null,
                        updatedAtMillis = doc.getLong("updatedAt") ?: 0L,
                    )
                }.filter { Distance.haversineMeters(center, it.location) <= radiusMeters }
                trySend(buddies)
            }
            awaitClose { reg.remove() }
        }
    }
}
