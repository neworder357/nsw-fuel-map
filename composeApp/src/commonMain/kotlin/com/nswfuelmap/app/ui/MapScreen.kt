package com.nswfuelmap.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nswfuelmap.app.MapView
import com.nswfuelmap.app.api.FuelApiClient
import com.nswfuelmap.app.viewmodel.FUEL_TYPES
import com.nswfuelmap.app.viewmodel.FuelViewModel
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun MapScreen(viewModel: FuelViewModel) {
    // Reading these state values makes the payload recompute when data changes.
    val markersJson = run {
        viewModel.stations; viewModel.prices; viewModel.selectedFuelType
        viewModel.mapPayloadJson()
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FUEL_TYPES.forEach { type ->
                FilterChip(
                    selected = viewModel.selectedFuelType == type,
                    onClick = { viewModel.selectFuelType(type) },
                    label = { Text(type) },
                )
            }
            Button(onClick = { viewModel.searchMapArea() }) { Text("Search this area") }
        }

        viewModel.error?.let { message ->
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(message, Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer)
                TextButton(onClick = { viewModel.refresh() }) { Text("Retry") }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            MapView(
                modifier = Modifier.fillMaxSize(),
                markersJson = markersJson,
                onMapMessage = { raw -> handleMapMessage(viewModel, raw) },
            )
            if (viewModel.isLoading) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
        }
    }
}

private fun handleMapMessage(viewModel: FuelViewModel, raw: String) {
    val obj = runCatching { FuelApiClient.json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return
    val lat = obj["lat"]?.jsonPrimitive?.double ?: return
    val lng = obj["lng"]?.jsonPrimitive?.double ?: return
    when (obj["type"]?.jsonPrimitive?.content) {
        "center" -> { viewModel.mapCenterLat = lat; viewModel.mapCenterLng = lng }
        "located" -> viewModel.onUserLocated(lat, lng)
    }
}
