package com.nswfuelmap.app.api

/**
 * Service NSW Fuel API credentials.
 *
 * WARNING: For production, move these into environment variables / a secrets manager
 * (e.g. BuildConfig fields injected from local.properties or CI secrets) and rotate them.
 * Never log these values.
 */
internal object ApiConstants {
    const val BASE_URL = "https://api.onegov.nsw.gov.au"
    const val TOKEN_PATH = "/oauth/client_credential/accesstoken"
    const val PRICES_BY_LOCATION_PATH = "/FuelPriceCheck/v2/fuel/prices/bylocation"

    const val API_KEY = "APWLG8FzHGF4IjMaHH30EqWDzP9IWQkP"
    const val API_SECRET = "MUWPfSreO17vppuk"
    const val AUTHORIZATION_HEADER = "Basic QVBXTEc4RnpIR0Y0SWpNYUhIMzBFcVdEelA5SVdRa1A6TVVXUGZTcmVPMTd2cHB1aw=="
}
