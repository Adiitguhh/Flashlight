package com.example.senter

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Tombol toggle di Quick Settings. */
class FlashlightTileService : TileService() {
    private var scope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        FlashlightStore.init(this)
        scope?.cancel()
        scope = CoroutineScope(Dispatchers.Main.immediate).also { sc ->
            sc.launch { FlashlightStore.state.collect { render(it) } }
        }
    }

    override fun onStopListening() {
        scope?.cancel()
        scope = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        FlashlightController.toggle(this)
    }

    private fun render(s: FlashState) {
        val tile = qsTile ?: return
        tile.state = if (s.isOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_label)
        if (Build.VERSION.SDK_INT >= 29) {
            tile.subtitle = when {
                !s.isOn -> "Mati"
                s.blink != BlinkMode.OFF -> "Berkedip: ${s.blink.label}"
                else -> "${s.brightness}%"
            }
        }
        tile.updateTile()
    }
}
