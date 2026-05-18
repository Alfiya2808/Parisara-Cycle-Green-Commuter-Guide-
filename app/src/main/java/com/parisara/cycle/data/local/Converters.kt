package com.parisara.cycle.data.local

import androidx.room.TypeConverter
import com.parisara.cycle.domain.model.LatLng

class Converters {
    @TypeConverter
    fun routeToString(points: List<LatLng>): String =
        points.joinToString(";") { "${it.lat},${it.lng}" }

    @TypeConverter
    fun stringToRoute(value: String): List<LatLng> {
        if (value.isBlank()) return emptyList()
        return value.split(";").mapNotNull { token ->
            val parts = token.split(",")
            if (parts.size == 2) {
                val lat = parts[0].toDoubleOrNull() ?: return@mapNotNull null
                val lng = parts[1].toDoubleOrNull() ?: return@mapNotNull null
                LatLng(lat, lng)
            } else null
        }
    }
}
