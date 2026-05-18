package com.parisara.cycle.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector

enum class TopLevel(val route: String, val label: String, val icon: ImageVector) {
    Map("map", "Ride", Icons.Filled.DirectionsBike),
    Stats("stats", "Eco", Icons.Filled.Insights),
    Buddies("buddies", "Buddies", Icons.Filled.Group),
    PitStops("pitstops", "Pit-Stops", Icons.Filled.LocalCafe),
    Profile("profile", "Me", Icons.Filled.Person),
}
