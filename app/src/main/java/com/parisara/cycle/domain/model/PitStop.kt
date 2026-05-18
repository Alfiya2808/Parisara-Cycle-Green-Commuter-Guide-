package com.parisara.cycle.domain.model

enum class PitStopType { REPAIR_SHOP, WATER_POINT, REST_AREA }

data class PitStop(
    val id: String,
    val name: String,
    val type: PitStopType,
    val location: LatLng,
    val note: String = "",
)
