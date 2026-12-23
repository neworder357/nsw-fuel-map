package com.nswfuelmap.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.nswfuelmap.app.ui.MapScreen
import com.nswfuelmap.app.ui.theme.NswFuelTheme
import com.nswfuelmap.app.viewmodel.FuelViewModel

/**
 * Platform map: renders [LEAFLET_MAP_HTML][com.nswfuelmap.app.map.LEAFLET_MAP_HTML],
 * pushes [markersJson] into it, and reports map messages (JSON strings) via [onMapMessage].
 */
@Composable
expect fun MapView(modifier: Modifier, markersJson: String, onMapMessage: (String) -> Unit)

@Composable
fun App() {
    val viewModel = remember { FuelViewModel() }
    DisposableEffect(Unit) { onDispose { viewModel.clear() } }
    LaunchedEffect(Unit) { viewModel.loadFuelPrices() }
    NswFuelTheme { MapScreen(viewModel) }
}
