package com.nswfuelmap.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nswfuelmap.app.api.FuelApiClient
import com.nswfuelmap.app.api.FuelApiClient.Companion.json
import com.nswfuelmap.app.api.models.MapMarker
import com.nswfuelmap.app.api.models.MapPayload
import com.nswfuelmap.app.api.models.Price
import com.nswfuelmap.app.api.models.Station
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

val FUEL_TYPES = listOf("U91", "E10", "P98", "DL", "PDL")

class FuelViewModel(private val api: FuelApiClient = FuelApiClient()) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var loadJob: Job? = null

    var stations by mutableStateOf(emptyList<Station>())
    var prices by mutableStateOf(emptyList<Price>())
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var userLat by mutableStateOf(-33.8688)
    var userLng by mutableStateOf(151.2093)
    var selectedFuelType by mutableStateOf("E10")
    var radiusKm by mutableStateOf(5)

    /** Latest map centre reported by the Leaflet page (used by "Search this area"). */
    var mapCenterLat = userLat
    var mapCenterLng = userLng
    private var recenterNext = false

    suspend fun loadFuelPrices() {
        isLoading = true
        error = null
        try {
            val res = api.getFuelPricesByLocation(userLat, userLng, radiusKm, selectedFuelType)
            stations = res.stations
            prices = res.prices
        } catch (e: Exception) {
            error = e.message ?: "Failed to load fuel prices"
        } finally {
            isLoading = false
        }
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = scope.launch { loadFuelPrices() }
    }

    fun selectFuelType(type: String) {
        if (type == selectedFuelType) return
        selectedFuelType = type
        refresh()
    }

    fun searchMapArea() {
        userLat = mapCenterLat
        userLng = mapCenterLng
        refresh()
    }

    fun onUserLocated(lat: Double, lng: Double) {
        userLat = lat; userLng = lng
        mapCenterLat = lat; mapCenterLng = lng
        recenterNext = true
        refresh()
    }

    /** Joins stations + prices for the selected fuel type into the JSON payload for the map. */
    fun mapPayloadJson(): String {
        val byCode = stations.associateBy { it.code }
        val markers = prices.filter { it.fueltype == selectedFuelType }.mapNotNull { p ->
            val s = byCode[p.stationcode] ?: return@mapNotNull null
            MapMarker(s.location.latitude, s.location.longitude, s.name, s.address, s.brand, p.fueltype, p.price, p.lastupdated)
        }
        val recenter = recenterNext.also { recenterNext = false }
        return json.encodeToString(MapPayload.serializer(), MapPayload(userLat, userLng, recenter, markers))
    }

    fun clear() = scope.cancel()
}
