package app.parkguard

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick-settings button: mark parking started or stopped by hand. */
class ParkingTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        update()
    }

    override fun onClick() {
        super.onClick()
        val p = Prefs(this)
        if (p.tracking) ParkingManager.stopParking(this, "manual")
        else ParkingManager.startParking(this, "manual")
        update()
    }

    private fun update() {
        val tile = qsTile ?: return
        val p = Prefs(this)
        val active = p.tracking
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (p.scheduled) "חניה מתוזמנת" else if (active) "חניה פעילה" else "התחלתי חניה"
        tile.updateTile()
    }

    companion object {
        fun refresh(c: Context) {
            try {
                TileService.requestListeningState(c, ComponentName(c, ParkingTileService::class.java))
            } catch (e: Exception) { }
        }
    }
}
