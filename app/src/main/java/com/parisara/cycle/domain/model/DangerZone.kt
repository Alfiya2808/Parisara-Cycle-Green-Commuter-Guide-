package com.parisara.cycle.domain.model

enum class DangerType { POTHOLE, DANGEROUS_INTERSECTION, BLOCKAGE, OTHER }

data class DangerZone(
    val id: String,
    val location: LatLng,
    val type: DangerType,
    val note: String,
    val reportedBy: String,
    val reportedAtMillis: Long,
)
