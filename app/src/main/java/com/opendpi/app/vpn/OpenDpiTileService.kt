package com.opendpi.app.vpn

import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.opendpi.app.MainActivity
import com.opendpi.app.model.ConnectionStatus

class OpenDpiTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val current = VpnStateManager.state.value.status
        if (current == ConnectionStatus.CONNECTED || current == ConnectionStatus.CONNECTING) {
            OpenDpiVpnService.stop(applicationContext)
        } else {
            val prepareIntent = VpnService.prepare(applicationContext)
            if (prepareIntent == null) {
                OpenDpiVpnService.start(applicationContext)
            } else {
                // Need user consent for VPN permission -> open main UI
                val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra(MainActivity.EXTRA_AUTO_START, true)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val pi = android.app.PendingIntent.getActivity(
                        this,
                        2,
                        launchIntent,
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                    )
                    startActivityAndCollapse(pi)
                } else {
                    @Suppress("DEPRECATION")
                    startActivityAndCollapse(launchIntent)
                }
            }
        }
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val runtime = VpnStateManager.state.value
        when (runtime.status) {
            ConnectionStatus.CONNECTED -> {
                tile.state = Tile.STATE_ACTIVE
                tile.label = "OpenDPI"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = runtime.activeProfileName.ifBlank { "Aktif" }
                }
            }
            ConnectionStatus.CONNECTING -> {
                tile.state = Tile.STATE_ACTIVE
                tile.label = "OpenDPI"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Bağlanıyor..."
                }
            }
            else -> {
                tile.state = Tile.STATE_INACTIVE
                tile.label = "OpenDPI"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Kapalı"
                }
            }
        }
        tile.updateTile()
    }
}
