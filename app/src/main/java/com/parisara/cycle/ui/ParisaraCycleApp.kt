package com.parisara.cycle.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.parisara.cycle.ui.navigation.TopLevel
import com.parisara.cycle.ui.screen.buddies.BuddiesScreen
import com.parisara.cycle.ui.screen.map.MapScreen
import com.parisara.cycle.ui.screen.pitstops.PitStopsScreen
import com.parisara.cycle.ui.screen.profile.ProfileScreen
import com.parisara.cycle.ui.screen.stats.StatsScreen

@Composable
fun ParisaraCycleApp() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                TopLevel.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = currentRoute == dest.route,
                        onClick = {
                            nav.navigate(dest.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(imageVector = dest.icon, contentDescription = dest.label)
                        },
                        label = { Text(dest.label) },
                    )
                }
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = TopLevel.Map.route,
            // Apply the full Scaffold padding so screen titles aren't clipped
            // under the status bar (we run edge-to-edge in MainActivity).
            modifier = Modifier.padding(padding),
        ) {
            composable(TopLevel.Map.route) { MapScreen() }
            composable(TopLevel.Stats.route) { StatsScreen() }
            composable(TopLevel.Buddies.route) { BuddiesScreen() }
            composable(TopLevel.PitStops.route) { PitStopsScreen() }
            composable(TopLevel.Profile.route) { ProfileScreen() }
        }
    }
}
