package com.nswfuelmap.app.map

/**
 * Single Leaflet/OpenStreetMap page shared by Android (WebView), iOS (WKWebView) and Web (iframe).
 *
 * Native -> map: call `window.updateMarkers(payload)` (or postMessage the payload JSON on web).
 * Map -> native: JSON messages {type:'center'|'located', lat, lng} sent through
 * AndroidBridge / webkit.messageHandlers.bridge / window.parent.postMessage.
 */
const val LEAFLET_MAP_HTML: String = """<!DOCTYPE html>
<html><head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>
html,body,#map{height:100%;width:100%;margin:0;padding:0}
.price-pin{background:#fff;border:2px solid #1565c0;border-radius:12px;padding:2px 6px;font:bold 12px sans-serif;color:#0d47a1;white-space:nowrap;box-shadow:0 1px 4px rgba(0,0,0,.4);text-align:center}
.price-pin.cheap{border-color:#2e7d32;color:#1b5e20}
.price-pin.dear{border-color:#c62828;color:#b71c1c}
.popup h3{margin:0 0 4px;font-size:14px}.popup p{margin:2px 0;font-size:12px}
</style>
</head><body>
<div id="map"></div>
<script>
var map = L.map('map').setView([-33.8688, 151.2093], 14);
L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
  maxZoom: 19, attribution: '&copy; OpenStreetMap contributors'
}).addTo(map);
var layer = L.layerGroup().addTo(map);

function esc(s){return String(s==null?'':s).replace(/[&<>"']/g,function(c){return {'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c];});}
function send(obj){
  var msg = JSON.stringify(obj);
  try {
    if (window.AndroidBridge) { AndroidBridge.postMessage(msg); }
    else if (window.webkit && webkit.messageHandlers && webkit.messageHandlers.bridge) { webkit.messageHandlers.bridge.postMessage(msg); }
    else if (window.parent && window.parent !== window) { window.parent.postMessage(msg, '*'); }
  } catch (e) {}
}

window.updateMarkers = function(p){
  if (typeof p === 'string') p = JSON.parse(p);
  layer.clearLayers();
  var ms = p.markers || [];
  var prices = ms.map(function(m){return m.price;}).sort(function(a,b){return a-b;});
  var lo = prices.length ? prices[Math.floor(prices.length/3)] : 0;
  var hi = prices.length ? prices[Math.floor(prices.length*2/3)] : 0;
  ms.forEach(function(m){
    var cls = m.price <= lo ? 'cheap' : (m.price >= hi ? 'dear' : '');
    var icon = L.divIcon({className:'', html:'<div class="price-pin '+cls+'">'+m.price.toFixed(1)+'</div>', iconSize:[52,22], iconAnchor:[26,11]});
    L.marker([m.lat, m.lng], {icon: icon}).addTo(layer).bindPopup(
      '<div class="popup"><h3>'+esc(m.name)+'</h3><p>'+esc(m.address)+'</p><p><b>'+esc(m.fuelType)+'</b>: '+m.price.toFixed(1)+' c/L</p><p>'+esc(m.brand)+(m.lastUpdated?' &middot; updated '+esc(m.lastUpdated):'')+'</p></div>');
  });
  if (p.recenter) map.setView([p.centerLat, p.centerLng], map.getZoom());
  return true;
};

window.addEventListener('message', function(e){
  if (typeof e.data !== 'string') return;
  try { var d = JSON.parse(e.data); if (d && d.markers) window.updateMarkers(d); } catch (err) {}
});

map.on('moveend', function(){ var c = map.getCenter(); send({type:'center', lat:c.lat, lng:c.lng}); });

if (navigator.geolocation) {
  navigator.geolocation.getCurrentPosition(function(pos){
    map.setView([pos.coords.latitude, pos.coords.longitude], 14);
    send({type:'located', lat:pos.coords.latitude, lng:pos.coords.longitude});
  }, function(){}, {timeout: 10000});
}
</script>
</body></html>"""

/** Base URL used when loading the HTML string, so CDN/tile requests have a secure origin. */
const val MAP_BASE_URL = "https://nswfuelmap.local/"
