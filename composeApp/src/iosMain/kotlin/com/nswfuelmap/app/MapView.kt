package com.nswfuelmap.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.nswfuelmap.app.map.LEAFLET_MAP_HTML
import com.nswfuelmap.app.map.MAP_BASE_URL
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSURL
import platform.Foundation.setValue
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKScriptMessage
import platform.WebKit.WKScriptMessageHandlerProtocol
import platform.WebKit.WKUserContentController
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject

/** Holds delegate references strongly (WKWebView keeps them weak) and the latest payload. */
private class IosMapController(var onMessage: (String) -> Unit) :
    NSObject(), WKNavigationDelegateProtocol, WKScriptMessageHandlerProtocol {
    var webView: WKWebView? = null
    var loaded = false
    var latestJson = ""

    fun push() {
        val wv = webView ?: return
        if (loaded && latestJson.isNotEmpty()) wv.evaluateJavaScript("window.updateMarkers($latestJson)", null)
    }

    override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
        loaded = true
        push()
    }

    override fun userContentController(
        userContentController: WKUserContentController,
        didReceiveScriptMessage: WKScriptMessage,
    ) {
        (didReceiveScriptMessage.body as? String)?.let(onMessage)
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun MapView(modifier: Modifier, markersJson: String, onMapMessage: (String) -> Unit) {
    val callback = rememberUpdatedState(onMapMessage)
    val controller = remember { IosMapController { msg -> callback.value(msg) } }

    UIKitView(
        modifier = modifier,
        factory = {
            val config = WKWebViewConfiguration().apply {
                preferences.setValue(true, forKey = "allowFileAccessFromFileURLs")
                userContentController.addScriptMessageHandler(controller, name = "bridge")
            }
            WKWebView(frame = CGRectZero.readValue(), configuration = config).also { wv ->
                wv.navigationDelegate = controller
                controller.webView = wv
                wv.loadHTMLString(LEAFLET_MAP_HTML, baseURL = NSURL.URLWithString(MAP_BASE_URL))
            }
        },
        update = {
            if (controller.latestJson != markersJson) {
                controller.latestJson = markersJson
                controller.push()
            }
        },
    )
}
