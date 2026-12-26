package com.karuhundeveloper.splitaudio.service

import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.karuhundeveloper.splitaudio.R
import com.karuhundeveloper.splitaudio.core.RuntimeState

/** Quick Settings tile mirroring teddyguard: one tap to start/stop SplitAudioService. */
class SplitAudioTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val active = RuntimeState.running.value
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.app_name)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(if (active) R.string.tile_on else R.string.tile_off)
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile)
        tile.updateTile()
    }

    override fun onClick() {
        if (RuntimeState.running.value) {
            SplitAudioService.stop(this)
            qsTile?.apply {
                state = Tile.STATE_INACTIVE
                updateTile()
            }
        } else {
            SplitAudioService.start(this)
            qsTile?.apply {
                state = Tile.STATE_ACTIVE
                updateTile()
            }
        }
    }
}
