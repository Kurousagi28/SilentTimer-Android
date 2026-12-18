package com.proyek.silenttimer.tile

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.proyek.silenttimer.domain.DurationCalculator
import com.proyek.silenttimer.domain.SilenceMode
import com.proyek.silenttimer.domain.TimerPresets
import com.proyek.silenttimer.system.AudioApplyResult
import com.proyek.silenttimer.system.SilentTimerController

class SilentQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val controller = SilentTimerController(this)
        controller.reconcileState()
        updateTileAppearance(controller)
    }

    override fun onClick() {
        super.onClick()
        val controller = SilentTimerController(this)
        val currentState = controller.store.loadState()

        if (currentState.isActive) {
            controller.cancelAndRestore(showRestoredNotification = false)
        } else {
            val preferred = controller.store.getPreferredMode()
            val result = controller.startTimer(
                durationMillis = TimerPresets.QUICK_TILE_DEFAULT_MILLIS,
                mode = preferred,
            )
            // If DND permission hasn't been granted yet, fall back to Vibrate so the 1-tap tile still works.
            if (result == AudioApplyResult.NeedsDndPermission && preferred == SilenceMode.DND_SILENT) {
                controller.startTimer(
                    durationMillis = TimerPresets.QUICK_TILE_DEFAULT_MILLIS,
                    mode = SilenceMode.VIBRATE,
                )
            }
        }

        updateTileAppearance(controller)
    }

    private fun updateTileAppearance(controller: SilentTimerController) {
        val tile = qsTile ?: return
        val state = controller.store.loadState()

        if (state.isActive) {
            tile.state = Tile.STATE_ACTIVE
            tile.label = "SilentTimer"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "Sampai ${DurationCalculator.formatClockTime(state.endTimeMillis)}"
            }
        } else {
            tile.state = Tile.STATE_INACTIVE
            tile.label = "SilentTimer"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "Tap: 1 jam"
            }
        }
        tile.updateTile()
    }
}
