package com.omersusin.ruta.service

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.omersusin.ruta.R
import com.omersusin.ruta.RutaApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Quick Settings tile for the daily tracking master switch (Stepsy
 * pattern from the RE adoption pack). Reflects RutaSettings
 * trackingEnabled and flips it through the exact same repository
 * path as the Settings switch, so widget, notifications, and the
 * service gate never disagree.
 */
class TrackingTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val enabled = (application as RutaApp).container.settingsRepository
                .settings.first().trackingEnabled
            qsTile?.apply {
                state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                icon = Icon.createWithResource(
                    this@TrackingTileService,
                    R.drawable.ic_stat_ruta,
                )
                label = getString(R.string.auto_start_label)
                updateTile()
            }
        }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val repository = (application as RutaApp).container.settingsRepository
            val currentlyEnabled = repository.settings.first().trackingEnabled
            val nowEnabled = !currentlyEnabled
            if (!nowEnabled && StepService.liveState.value.isRecording) {
                qsTile?.apply {
                    state = Tile.STATE_ACTIVE
                    updateTile()
                }
                return@launch
            }
            repository.setTrackingEnabled(nowEnabled)
            if (nowEnabled) {
                val activityGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                    this@TrackingTileService,
                    android.Manifest.permission.ACTIVITY_RECOGNITION,
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (activityGranted) {
                    runCatching { StepService.start(this@TrackingTileService) }
                }
            } else {
                StepService.stopCounting(this@TrackingTileService)
            }
            qsTile?.apply {
                state = if (nowEnabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                updateTile()
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
