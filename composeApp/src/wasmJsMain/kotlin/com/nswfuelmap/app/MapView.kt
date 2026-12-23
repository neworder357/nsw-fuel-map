package com.nswfuelmap.app

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import com.nswfuelmap.app.map.LEAFLET_MAP_HTML
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLIFrameElement
import org.w3c.dom.MessageEvent
import org.w3c.dom.events.Event

private fun isJsString(value: JsAny?): Boolean = js("typeof value === 'string'")

private class WebMapController {
    val iframe: HTMLIFrameElement = (document.createElement("iframe") as HTMLIFrameElement).apply {
        style.position = "absolute"
        style.border = "0"
        style.zIndex = "10"
        srcdoc = LEAFLET_MAP_HTML
    }
    var loaded = false
    var disposed = false
    var latestJson = ""

    fun push() {
        if (loaded && latestJson.isNotEmpty()) iframe.contentWindow?.postMessage(latestJson.toJsString(), "*")
    }
}

/**
 * Compose for Web draws to a canvas, so the Leaflet page is rendered in an absolutely positioned
 * same-origin iframe kept in sync with this composable's bounds.
 */
@Composable
actual fun MapView(modifier: Modifier, markersJson: String, onMapMessage: (String) -> Unit) {
    val controller = remember { WebMapController() }
    val callback = rememberUpdatedState(onMapMessage)
    val density = LocalDensity.current.density

    DisposableEffect(controller) {
        controller.iframe.addEventListener("load", { _: Event ->
            controller.loaded = true
            controller.push()
        })
        window.addEventListener("message", { e: Event ->
            val event = e as MessageEvent
            val data = event.data
            if (!controller.disposed && event.source == controller.iframe.contentWindow && isJsString(data)) {
                callback.value(data!!.unsafeCast<JsString>().toString())
            }
        })
        document.body?.appendChild(controller.iframe)
        onDispose {
            controller.disposed = true
            controller.iframe.remove()
        }
    }

    LaunchedEffect(markersJson) {
        controller.latestJson = markersJson
        controller.push()
    }

    Box(modifier.onGloballyPositioned { coords ->
        val b = coords.boundsInWindow()
        controller.iframe.style.left = "${b.left / density}px"
        controller.iframe.style.top = "${b.top / density}px"
        controller.iframe.style.width = "${b.width / density}px"
        controller.iframe.style.height = "${b.height / density}px"
    })
}
