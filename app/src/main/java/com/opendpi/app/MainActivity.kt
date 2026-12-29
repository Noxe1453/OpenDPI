package com.opendpi.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.opendpi.app.model.ConnectionStatus
import com.opendpi.app.ui.MainViewModel
import com.opendpi.app.ui.OpenDpiApp
import com.opendpi.app.ui.QuickScenarioMode
import com.opendpi.app.ui.theme.OpenDpiTheme
import com.opendpi.app.vpn.OpenDpiVpnService
import com.opendpi.app.vpn.VpnStateManager

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            OpenDpiVpnService.start(applicationContext)
        } else {
            VpnStateManager.log("VPN izni kullanıcı tarafından reddedildi.", "WARN")
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional notification permission */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        requestNotificationPermissionIfNeeded()

        handleLaunchIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            OpenDpiTheme(
                themeMode = settings.themeMode,
                accentSkin = settings.accentSkin
            ) {
                OpenDpiApp(
                    viewModel = viewModel,
                    onToggleVpn = { toggleVpn() },
                    onStartVpn = { startVpnWithPermissionCheck() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshBatteryExemption()
        viewModel.refreshUsageAccess()
        viewModel.refreshWifiState()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(launchIntent: Intent?) {
        when (launchIntent?.action) {
            ACTION_SHORTCUT_TOGGLE -> toggleVpn()
            ACTION_SHORTCUT_GAMING -> {
                viewModel.applyQuickScenario(QuickScenarioMode.GAMING)
                val status = VpnStateManager.state.value.status
                if (status != ConnectionStatus.CONNECTED && status != ConnectionStatus.CONNECTING) {
                    startVpnWithPermissionCheck()
                }
            }
            else -> {
                if (launchIntent?.getBooleanExtra(EXTRA_AUTO_START, false) == true) {
                    startVpnWithPermissionCheck()
                }
            }
        }
    }

    private fun toggleVpn() {
        val status = VpnStateManager.state.value.status
        if (status == ConnectionStatus.CONNECTED || status == ConnectionStatus.CONNECTING) {
            OpenDpiVpnService.stop(applicationContext)
        } else {
            startVpnWithPermissionCheck()
        }
    }

    private fun startVpnWithPermissionCheck() {
        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            OpenDpiVpnService.start(applicationContext)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    companion object {
        const val EXTRA_AUTO_START = "extra_auto_start"
        const val ACTION_SHORTCUT_TOGGLE = "com.opendpi.app.SHORTCUT_TOGGLE"
        const val ACTION_SHORTCUT_GAMING = "com.opendpi.app.SHORTCUT_GAMING"
    }
}
