package com.parisara.cycle.domain.model

data class MonthlyStat(
    val yearMonth: String, // "YYYY-MM"
    val totalDistanceMeters: Double,
    val totalCo2Grams: Double,
    val rides: Int,
)
