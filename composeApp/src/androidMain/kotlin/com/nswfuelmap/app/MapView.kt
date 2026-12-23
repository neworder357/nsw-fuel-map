package com.nswfuelmap.app

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.nswfuelmap.app.map.LEAFLET_MAP_HTML
import com.nswfuelmap.app.map.MAP_BASE_URL

private class MapState {
    var loaded = false
    var latestJson = ""
    fun push(webView: WebView) {
        if (loaded && latestJson.isNotEmpty()) webView.evaluateJavascript("window.updateMarkers($latestJson)", null)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun MapView(modifier: Modifier, markersJson: String, onMapMessage: (String) -> Unit) {
    val state = remember { MapState() }
    val callback = rememberUpdatedState(onMapMessage)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.setGeolocationEnabled(true)
                addJavascriptInterface(object {
                    @JavascriptInterface
                    fun postMessage(message: String) {
                        mainHandler.post { callback.value(message) }
                    }
                }, "AndroidBridge")
                webChromeClient = object : WebChromeClient() {
                    override fun onGeolocationPermissionsShowPrompt(
                        origin: String?,
                        callback: GeolocationPermissions.Callback?,
                    ) {
                        callback?.invoke(origin, true, false)
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String?) {
                        state.loaded = true
                        state.push(view)
                    }
                }
                loadDataWithBaseURL(MAP_BASE_URL, LEAFLET_MAP_HTML, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            if (state.latestJson != markersJson) {
                state.latestJson = markersJson
                state.push(webView)
            }
        },
    )
}
