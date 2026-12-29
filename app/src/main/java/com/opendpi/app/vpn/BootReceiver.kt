package com.opendpi.app.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.opendpi.app.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = PreferencesRepository(context.applicationContext)
                val settings = repo.getCurrentSettings()
                if (settings.autoStartOnBoot && VpnService.prepare(context) == null) {
                    OpenDpiVpnService.start(context.applicationContext)
                }
                if (settings.appTriggerEnabled && settings.appTriggerPackages.isNotEmpty()) {
                    AppTriggerService.sync(context.applicationContext, true, true)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
