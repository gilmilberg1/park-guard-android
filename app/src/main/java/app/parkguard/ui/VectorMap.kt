package app.parkguard.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * The light map: OpenFreeMap's "Bright" style, drawn on the phone by MapLibre.
 * No key or account. The style is tidied once (no shop, bus-stop or house-number
 * marks, Hebrew names first) and kept on the phone; MapLibre keeps the map pieces
 * it has shown, so places you have seen also draw without the network.
 */
object VectorStyle {
    const val ATTRIBUTION = "© OpenFreeMap · © OpenMapTiles · © OpenStreetMap"
    private const val URL_BRIGHT = "https://tiles.openfreemap.org/styles/bright"
    private const val MAX_AGE = 7L * 24 * 3600 * 1000

    /** The tidied style JSON, from the phone if fresh, else from the network, else an old copy. Null if none. */
    suspend fun load(context: Context): String? = withContext(Dispatchers.IO) {
        val f = File(context.filesDir, "map-style-bright.json")
        if (f.exists() && System.currentTimeMillis() - f.lastModified() < MAX_AGE) return@withContext f.readText()
        val fresh = try {
            val c = URL(URL_BRIGHT).openConnection() as HttpURLConnection
            c.connectTimeout = 8000
            c.readTimeout = 8000
            c.setRequestProperty("User-Agent", "ParkGuard-Android")
            try { if (c.responseCode == 200) c.inputStream.bufferedReader().readText() else null } finally { c.disconnect() }
        } catch (e: Exception) { null }
        val tidy = fresh?.let { runCatching { tidy(it) }.getOrNull() }
        if (tidy != null) {
            runCatching { f.writeText(tidy) }
            return@withContext tidy
        }
        if (f.exists()) f.readText() else null
    }

    private val hidden = Regex("poi|transit|aerodrome|housenumber")

    fun tidy(json: String): String {
        val style = JSONObject(json)
        val layers = style.getJSONArray("layers")
        val kept = JSONArray()
        for (i in 0 until layers.length()) {
            val l = layers.getJSONObject(i)
            if (hidden.containsMatchIn(l.optString("id"))) continue
            l.optJSONObject("layout")?.let { lay ->
                if (lay.has("text-field")) lay.put("text-field", JSONArray("""["coalesce",["get","name:he"],["get","name"]]"""))
            }
            kept.put(l)
        }
        style.put("layers", kept)
        return style.toString()
    }
}

/**
 * MapLibre's map under the app's own drawing. Drag and pinch move it (no turning or
 * tilting). While [follow] is on, the camera follows [center], [zoom] (MapLibre's scale,
 * one step below the tile zoom) and [anchorY] (where the center sits, as a share of the
 * height); a new [home] brings it back. Finger moves are reported through [onUserMove].
 * Calls [onReady] with false if the style can't be had, so the caller can fall back.
 */
@Composable
fun VectorMap(
    modifier: Modifier, center: GeoPoint, zoom: Double, anchorY: Double, heightPx: Int,
    follow: Boolean, home: Int,
    onReady: (Boolean) -> Unit,
    onUserMove: (lat: Double, lng: Double, zoom: Double) -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var style by remember { mutableStateOf<String?>(null) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    LaunchedEffect(Unit) {
        style = VectorStyle.load(context)
        if (style == null) onReady(false)
    }
    val view = remember {
        MapLibre.getInstance(context)
        MapView(context, MapLibreMapOptions.createFromAttributes(context).textureMode(true)).apply {
            onCreate(null)
            getMapAsync { m ->
                m.uiSettings.setAllGesturesEnabled(true)
                m.uiSettings.isRotateGesturesEnabled = false
                m.uiSettings.isTiltGesturesEnabled = false
                m.setMinZoomPreference(10.0)
                m.setMaxZoomPreference(17.8)
                m.uiSettings.isLogoEnabled = false
                m.uiSettings.isAttributionEnabled = false
                m.uiSettings.isCompassEnabled = false
                map = m
            }
        }
    }
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> view.onStart()
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                Lifecycle.Event.ON_STOP -> view.onStop()
                else -> {}
            }
        }
        lifecycle.addObserver(obs)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) view.onStart()
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view.onResume()
        onDispose {
            lifecycle.removeObserver(obs)
            view.onPause()
            view.onStop()
            view.onDestroy()
        }
    }
    val m = map
    val json = style
    val report by rememberUpdatedState(onUserMove)
    LaunchedEffect(m) {
        val mm = m ?: return@LaunchedEffect
        var byUser = false
        mm.addOnCameraMoveStartedListener { reason -> byUser = reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE }
        mm.addOnCameraMoveListener {
            if (byUser) mm.cameraPosition.target?.let { t -> report(t.latitude, t.longitude, mm.cameraPosition.zoom) }
        }
        mm.addOnCameraIdleListener { byUser = false }
    }
    LaunchedEffect(m, json) {
        if (m != null && json != null) m.setStyle(Style.Builder().fromJson(json)) { onReady(true) }
    }
    LaunchedEffect(m, if (follow) center else null, if (follow) zoom else null, anchorY, heightPx, home) {
        val mm = m ?: return@LaunchedEffect
        if (!follow) return@LaunchedEffect
        val h = heightPx.toDouble()
        if (h <= 0) return@LaunchedEffect
        // Padding moves the center to the same spot the app's drawing uses.
        val top = maxOf(0.0, (2 * anchorY - 1) * h)
        val bottom = maxOf(0.0, (1 - 2 * anchorY) * h)
        mm.cameraPosition = CameraPosition.Builder()
            .target(LatLng(center.lat, center.lng)).zoom(zoom).padding(0.0, top, 0.0, bottom).build()
    }
    AndroidView(factory = { view }, modifier = modifier)
}
