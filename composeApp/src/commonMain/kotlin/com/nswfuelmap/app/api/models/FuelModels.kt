package com.nswfuelmap.app.api.models

import kotlinx.serialization.Serializable

@Serializable
data class AccessTokenResponse(val access_token: String, val expires_in: String = "3599")

@Serializable
data class Station(
    val brandid: String = "",
    val stationid: String = "",
    val brand: String = "",
    val code: String,
    val name: String = "",
    val address: String = "",
    val location: Location,
)

@Serializable
data class Location(val latitude: Double, val longitude: Double)

@Serializable
data class Price(
    val stationcode: String,
    val fueltype: String,
    val price: Double,
    val lastupdated: String = "",
)

@Serializable
data class FuelPricesResponse(
    val stations: List<Station> = emptyList(),
    val prices: List<Price> = emptyList(),
)

/** Flattened marker sent to the Leaflet map as JSON. */
@Serializable
data class MapMarker(
    val lat: Double,
    val lng: Double,
    val name: String,
    val address: String,
    val brand: String,
    val fuelType: String,
    val price: Double,
    val lastUpdated: String,
)

@Serializable
data class MapPayload(
    val centerLat: Double,
    val centerLng: Double,
    val recenter: Boolean,
    val markers: List<MapMarker>,
)
