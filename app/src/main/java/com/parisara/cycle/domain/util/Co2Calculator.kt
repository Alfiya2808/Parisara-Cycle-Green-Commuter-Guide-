package com.parisara.cycle.domain.util

/**
 * Brief specifies 1 km cycled = 120 g CO2 saved (vs an equivalent ICE car commute).
 */
object Co2Calculator {
    private const val GRAMS_PER_KM = 120.0

    fun gramsSaved(distanceMeters: Double): Double =
        (distanceMeters / 1000.0) * GRAMS_PER_KM

    fun formatGrams(grams: Double): String = when {
        grams >= 1000.0 -> String.format("%.2f kg", grams / 1000.0)
        else -> String.format("%.0f g", grams)
    }

    fun formatDistance(meters: Double): String = when {
        meters >= 1000.0 -> String.format("%.2f km", meters / 1000.0)
        else -> String.format("%.0f m", meters)
    }
}
