package app.parkguard.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

/** A place on the map. */
data class GeoPoint(val lat: Double, val lng: Double)

/** Web-map tile math (the same grid every web map uses). Positions are in tiles at zoom z. */
object TileMath {
    const val EARTH = 40_075_016.686

    fun x(lng: Double, z: Int): Double = (lng + 180.0) / 360.0 * 2.0.pow(z)

    fun y(lat: Double, z: Int): Double {
        val r = Math.toRadians(lat)
        return (1.0 - ln(tan(r) + 1.0 / cos(r)) / PI) / 2.0 * 2.0.pow(z)
    }

    /** Meters covered by one tile at this latitude and zoom. */
    fun metersPerTile(lat: Double, z: Double): Double = EARTH * cos(Math.toRadians(lat)) / 2.0.pow(z)
}

/** Where map pictures come from. The app loads them from the network; screenshot tests hand them in. */
interface TileSource {
    fun cached(z: Int, x: Int, y: Int): ImageBitmap?
    suspend fun load(z: Int, x: Int, y: Int): ImageBitmap?
}

/**
 * Free map pictures from OpenStreetMap. No key or account. The dark look tints the same
 * pictures on the phone, so there is one download for both looks.
 * Each picture is kept on the phone for 30 days, so a street you park on often loads
 * without the network and without using battery on downloads.
 */
class NetTileSource(cacheDir: File) : TileSource {
    private val dir = File(cacheDir, "tiles").apply { mkdirs() }

    override fun cached(z: Int, x: Int, y: Int): ImageBitmap? = mem.get(key(z, x, y))

    override suspend fun load(z: Int, x: Int, y: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        val k = key(z, x, y)
        mem.get(k)?.let { return@withContext it }
        val f = File(dir, "$k.png")
        val fresh = f.exists() && System.currentTimeMillis() - f.lastModified() < MAX_AGE
        val bytes = (if (fresh) f.readBytes() else null)
            ?: download(z, x, y)?.also { runCatching { f.writeBytes(it) } }
            ?: if (f.exists()) f.readBytes() else null // old copy beats nothing when offline
        bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }?.asImageBitmap()?.also { mem.put(k, it) }
    }

    companion object {
        const val ATTRIBUTION = "© OpenStreetMap"
        private const val MAX_AGE = 30L * 24 * 3600 * 1000
        private val mem = LruCache<String, ImageBitmap>(40)

        private fun key(z: Int, x: Int, y: Int) = "osm-$z-$x-$y"

        fun url(z: Int, x: Int, y: Int) = "https://tile.openstreetmap.org/$z/$x/$y.png"

        fun download(z: Int, x: Int, y: Int): ByteArray? = try {
            val c = URL(url(z, x, y)).openConnection() as HttpURLConnection
            c.connectTimeout = 8000
            c.readTimeout = 8000
            // OpenStreetMap asks every app to name itself.
            c.setRequestProperty("User-Agent", "ParkGuard-Android/1.4")
            try {
                if (c.responseCode == 200) c.inputStream.use { it.readBytes() } else null
            } finally {
                c.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }
}

/** Set by screenshot tests; the app leaves it empty and uses [NetTileSource]. */
val LocalTiles = staticCompositionLocalOf<TileSource?> { null }

/** For screenshot tests: a ready picture of the whole map area, drawn in place of tiles. */
val LocalMapImage = staticCompositionLocalOf<ImageBitmap?> { null }
