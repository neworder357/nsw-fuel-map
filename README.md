# NSW Fuel Map

A Kotlin Multiplatform + Compose Multiplatform app (Android, iOS, Web) that shows live NSW fuel prices on an OpenStreetMap map, using the Service NSW **Fuel Price Check API**.

## Features
- OpenStreetMap tiles rendered with Leaflet.js
- A price label on every station marker, coloured green, blue or red for cheap, mid or expensive
- Tap a marker to see the station name, address, fuel type, price and when it was last updated
- Fuel type filter chips: U91, E10, P98, DL, PDL
- Centres on your location if you allow location access, otherwise on Sydney CBD (-33.8688, 151.2093)
- A "Search this area" button that reloads prices around the current map centre
- A loading spinner, plus an error banner with a Retry button

## Architecture
```
composeApp/src/
├── commonMain/   shared code: API client, models, ViewModel, Compose UI, Leaflet HTML
│   ├── api/ApiConstants.kt          API credentials and endpoints
│   ├── api/FuelApiClient.kt         Ktor client: OAuth token (cached) + prices by location
│   ├── api/models/FuelModels.kt     kotlinx.serialization models
│   ├── map/LeafletMapHtml.kt        ONE Leaflet page shared by all platforms
│   ├── viewmodel/FuelViewModel.kt   Compose state + coroutine scope
│   ├── ui/MapScreen.kt, ui/theme/   Compose UI
│   └── App.kt                       entry composable + `expect fun MapView`
├── androidMain/  MainActivity + `actual MapView` (Android WebView)
├── iosMain/      MainViewController + `actual MapView` (WKWebView in UIKitView)
└── wasmJsMain/   main.kt (ComposeViewport) + `actual MapView` (Leaflet in an iframe over the canvas)
iosApp/           SwiftUI Xcode project (iOS 16+) that embeds the ComposeApp framework
```
- **Ktor engines:** CIO on Android, Darwin on iOS, Js on Web (wasmJs).
- **Sending data to the map:** the shared code builds a JSON payload, and the platform calls `window.updateMarkers(payload)`. On the web this is done with `postMessage` instead.
- **Messages from the map:** `{type:"center"|"located", lat, lng}` are sent back through `AndroidBridge`, `webkit.messageHandlers.bridge` or `window.parent.postMessage`, depending on the platform.

## Building
Requirements: JDK 17+, Android SDK (API 34), and Xcode 15+ on macOS for iOS.

| Target  | Command / steps |
|---------|-----------------|
| Android | `./gradlew :composeApp:assembleDebug` (or run `composeApp` from Android Studio) |
| iOS     | Open `iosApp/iosApp.xcodeproj` in Xcode, choose your signing team, and Run. A build phase calls `./gradlew :composeApp:embedAndSignAppleFrameworkForXcode`. |
| Web     | `./gradlew :composeApp:wasmJsBrowserDevelopmentRun`, then open the URL that is printed (default http://localhost:8080) |

Production web bundle: `./gradlew :composeApp:wasmJsBrowserDistribution`, output in `composeApp/build/dist/wasmJs/productionExecutable`.

### Web target note: CORS
`api.onegov.nsw.gov.au` may not send CORS headers. If so, browsers will block direct calls from the web app. If that happens, route the requests through a small backend proxy and point `ApiConstants.BASE_URL` at it. Android and iOS are not affected.

## API credentials
The credentials are stored as constants in `composeApp/src/commonMain/kotlin/com/nswfuelmap/app/api/ApiConstants.kt`.

> ⚠️ This repository is **public**, so these credentials are visible to anyone. For production:
> 1. rotate the key and secret in the [NSW API portal](https://api.nsw.gov.au/)
> 2. keep them out of source control, for example injected from `local.properties` or CI secrets, or kept behind a backend proxy

API flow:
1. `POST /oauth/client_credential/accesstoken?grant_type=client_credentials` with a Basic auth header returns a Bearer token. The token is cached until 60 seconds before it expires.
2. `GET /FuelPriceCheck/v2/fuel/prices/bylocation?latitude=&longitude=&radius=&fueltype=` with the headers `Authorization: Bearer …`, `apikey` and `transactionid`.

## Attribution
Map data © OpenStreetMap contributors. Fuel data © NSW Government (FuelCheck).
