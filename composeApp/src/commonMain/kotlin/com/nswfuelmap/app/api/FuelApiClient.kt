package com.nswfuelmap.app.api

import com.nswfuelmap.app.api.models.AccessTokenResponse
import com.nswfuelmap.app.api.models.FuelPricesResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class FuelApiException(message: String) : Exception(message)

/** Ktor client for the Service NSW Fuel Price Check API. Engine is chosen per platform. */
class FuelApiClient(
    private val client: HttpClient = HttpClient {
        install(ContentNegotiation) { json(json) }
    },
) {
    private val tokenMutex = Mutex()
    private var cachedToken: String? = null
    private var tokenExpiry: TimeMark? = null

    /** Returns a cached Bearer token, refreshing it 60s before it expires. */
    suspend fun getAccessToken(): String = tokenMutex.withLock {
        val token = cachedToken
        val expiry = tokenExpiry
        if (token != null && expiry != null && expiry.hasNotPassedNow()) return token

        val response = client.post(ApiConstants.BASE_URL + ApiConstants.TOKEN_PATH) {
            parameter("grant_type", "client_credentials")
            header(HttpHeaders.Authorization, ApiConstants.AUTHORIZATION_HEADER)
            // The NSW gateway rejects POSTs without Content-Length, so send an empty body.
            setBody("")
        }
        if (!response.status.isSuccess()) {
            throw FuelApiException("Token request failed (HTTP ${response.status.value})")
        }
        val parsed = json.decodeFromString<AccessTokenResponse>(response.bodyAsText())
        val lifetime = (parsed.expires_in.toLongOrNull() ?: 3599L) - 60L
        cachedToken = parsed.access_token
        tokenExpiry = TimeSource.Monotonic.markNow() + lifetime.coerceAtLeast(30L).seconds
        parsed.access_token
    }

    suspend fun getFuelPricesByLocation(
        lat: Double,
        lng: Double,
        radius: Int,
        fuelType: String = "E10",
    ): FuelPricesResponse {
        val token = getAccessToken()
        val response = client.get(ApiConstants.BASE_URL + ApiConstants.PRICES_BY_LOCATION_PATH) {
            header(HttpHeaders.Authorization, "Bearer $token")
            header("apikey", ApiConstants.API_KEY)
            header("transactionid", Random.nextLong(1, Long.MAX_VALUE).toString())
            contentType(ContentType.Application.Json)
            parameter("latitude", lat)
            parameter("longitude", lng)
            parameter("radius", radius)
            parameter("fueltype", fuelType)
        }
        if (response.status.value == 401) {
            tokenMutex.withLock { cachedToken = null }
        }
        if (!response.status.isSuccess()) {
            throw FuelApiException("Fuel price request failed (HTTP ${response.status.value})")
        }
        return json.decodeFromString(response.bodyAsText())
    }

    companion object {
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }
    }
}
