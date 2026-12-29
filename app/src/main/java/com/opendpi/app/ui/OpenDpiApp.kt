package com.opendpi.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opendpi.app.model.AppSettings
import com.opendpi.app.model.ConnectionStatus
import com.opendpi.app.model.DiagnosticTargetResult
import com.opendpi.app.model.DnsBenchmarkResult
import com.opendpi.app.model.DnsProviders
import com.opendpi.app.model.DpiProfiles
import com.opendpi.app.model.LogEntry
import com.opendpi.app.model.NetworkKind
import com.opendpi.app.model.ProfileTestResult
import com.opendpi.app.model.SplitTunnelMode
import com.opendpi.app.ui.theme.AmberWarning
import com.opendpi.app.ui.theme.BorderSubtle
import com.opendpi.app.ui.theme.DeepBackground
import com.opendpi.app.ui.theme.EmeraldGlow
import com.opendpi.app.ui.theme.EmeraldPrimary
import com.opendpi.app.ui.theme.RoseError
import com.opendpi.app.ui.theme.SkyAccent
import com.opendpi.app.ui.theme.SurfaceCard
import com.opendpi.app.ui.theme.SurfaceCardVariant
import com.opendpi.app.ui.theme.TextPrimary
import com.opendpi.app.ui.theme.TextSecondary
import com.opendpi.app.vpn.VpnRuntimeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
fun OpenDpiApp(
    viewModel: MainViewModel,
    onToggleVpn: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val vpnState by viewModel.vpnState.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val testResults by viewModel.testResults.collectAsState()
    val isTesting by viewModel.isTestingProfiles.collectAsState()
    val diagnosticResults by viewModel.diagnosticResults.collectAsState()
    val isRunningDiagnostics by viewModel.isRunningDiagnostics.collectAsState()
    val dnsBenchmarks by viewModel.dnsBenchmarks.collectAsState()
    val isBenchmarkingDns by viewModel.isBenchmarkingDns.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val appsLoading by viewModel.appsLoading.collectAsState()
    val batteryExempt by viewModel.batteryExempt.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = remember {
        listOf(
            NavTab("Ana Sayfa", Icons.Rounded.Shield),
            NavTab("Profiller", Icons.Rounded.Tune),
            NavTab("Ayarlar", Icons.Rounded.Settings),
            NavTab("Günlük", Icons.Rounded.Terminal)
        )
    }

    Scaffold(
        containerColor = DeepBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceCard,
                tonalElevation = 0.dp
            ) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> HomeScreen(
                    vpnState = vpnState,
                    settings = settings,
                    isTesting = isTesting,
                    diagnosticResults = diagnosticResults,
                    isRunningDiagnostics = isRunningDiagnostics,
                    onToggleVpn = onToggleVpn,
                    onOpenProfiles = { selectedTab = 1 },
                    onStartAutoTest = {
                        selectedTab = 1
                        viewModel.runProfileAutoTest()
                    },
                    onRunLiveAccessTest = viewModel::runLiveAccessTest
                )
                1 -> ProfilesScreen(
                    settings = settings,
                    testResults = testResults,
                    isTesting = isTesting,
                    onSelectProfile = viewModel::selectProfile,
                    onSeparateMobileToggle = viewModel::setSeparateMobileProfile,
                    onSelectMobileProfile = viewModel::selectMobileProfile,
                    onUpdateCustomArgs = viewModel::updateCustomArgs,
                    onRunAutoTest = viewModel::runProfileAutoTest
                )
                2 -> SettingsScreen(
                    settings = settings,
                    installedApps = installedApps,
                    appsLoading = appsLoading,
                    dnsBenchmarks = dnsBenchmarks,
                    isBenchmarkingDns = isBenchmarkingDns,
                    batteryExempt = batteryExempt,
                    onRefreshBattery = viewModel::refreshBatteryExemption,
                    onLoadApps = viewModel::loadInstalledAppsIfNeeded,
                    onDohToggle = viewModel::setDohEnabled,
                    onHijackDnsToggle = viewModel::setHijackAllDns,
                    onSelectDnsProvider = viewModel::selectDnsProvider,
                    onCustomDohUrlSave = viewModel::setCustomDohUrl,
                    onRunDnsBenchmark = viewModel::runDnsBenchmark,
                    onSplitModeChange = viewModel::setSplitTunnelMode,
                    onTogglePackage = viewModel::toggleAppPackage,
                    onSelectPopularApps = viewModel::selectPopularBlockedApps,
                    onClearSelectedApps = viewModel::clearSelectedApps,
                    onIpv6Toggle = viewModel::setIpv6Enabled,
                    onAutoStartToggle = viewModel::setAutoStartOnBoot,
                    onExportConfig = {
                        val json = viewModel.exportConfigJson()
                        uiScope.launch { snackbarHostState.showSnackbar("Yapılandırma panoya kopyalandı.") }
                        json
                    },
                    onImportConfig = viewModel::importConfigJson
                )
                3 -> LogsScreen(
                    logs = logs,
                    onClear = viewModel::clearLogs,
                    onCopied = {
                        uiScope.launch { snackbarHostState.showSnackbar("Günlük panoya kopyalandı.") }
                    }
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    vpnState: VpnRuntimeState,
    settings: AppSettings,
    isTesting: Boolean,
    diagnosticResults: List<DiagnosticTargetResult>,
    isRunningDiagnostics: Boolean,
    onToggleVpn: () -> Unit,
    onOpenProfiles: () -> Unit,
    onStartAutoTest: () -> Unit,
    onRunLiveAccessTest: (String) -> Unit
) {
    val isConnected = vpnState.status == ConnectionStatus.CONNECTED
    val isBusy = vpnState.status == ConnectionStatus.CONNECTING ||
        vpnState.status == ConnectionStatus.STOPPING

    var customSite by remember { mutableStateOf("") }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    LaunchedEffect(vpnState.connectedSinceMs, isConnected) {
        if (isConnected && vpnState.connectedSinceMs != null) {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - vpnState.connectedSinceMs) / 1000L)
                    .coerceAtLeast(0L)
                delay(1000L)
            }
        } else {
            elapsedSeconds = 0L
        }
    }

    val activeProfile = DpiProfiles.findById(
        if (isConnected && vpnState.activeProfileId.isNotBlank()) vpnState.activeProfileId
        else settings.selectedProfileId
    )
    val activeDns = DnsProviders.findById(settings.dnsProviderId)

    val ringColor by animateColorAsState(
        targetValue = when (vpnState.status) {
            ConnectionStatus.CONNECTED -> EmeraldPrimary
            ConnectionStatus.CONNECTING, ConnectionStatus.STOPPING -> AmberWarning
            ConnectionStatus.ERROR -> RoseError
            ConnectionStatus.DISCONNECTED -> SkyAccent
        },
        animationSpec = tween(400),
        label = "ringColor"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isConnected || isBusy) 1.12f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isBusy) 700 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "OpenDPI",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Açık Kaynak DPI Bypass • Minimum Ping",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isConnected) {
                        NetworkBadge(kind = vpnState.networkKind)
                    }
                    StatusChip(status = vpnState.status)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(226.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    ringColor.copy(alpha = 0.28f),
                                    ringColor.copy(alpha = 0.04f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Surface(
                    modifier = Modifier
                        .size(162.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isTesting, onClick = onToggleVpn),
                    shape = CircleShape,
                    color = if (isConnected) Color(0xFF064E3B) else SurfaceCard,
                    border = BorderStroke(3.dp, ringColor),
                    shadowElevation = 12.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(44.dp),
                                color = ringColor,
                                strokeWidth = 3.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = if (isConnected) "Kapat" else "Aç",
                                tint = if (isConnected) EmeraldGlow else TextPrimary,
                                modifier = Modifier.size(54.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when (vpnState.status) {
                                ConnectionStatus.CONNECTED -> "KAPAT"
                                ConnectionStatus.CONNECTING -> "BAĞLANIYOR"
                                ConnectionStatus.STOPPING -> "DURDURULUYOR"
                                else -> "BAŞLAT"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            letterSpacing = 1.sp,
                            color = if (isConnected) EmeraldGlow else TextPrimary
                        )
                    }
                }
            }
        }

        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when (vpnState.status) {
                        ConnectionStatus.CONNECTED -> "Özgür Erişim Aktif • ${formatDuration(elapsedSeconds)}"
                        ConnectionStatus.CONNECTING -> "Yerel tünel ve şifreli DNS hazırlanıyor..."
                        ConnectionStatus.STOPPING -> "Bağlantı kapatılıyor..."
                        ConnectionStatus.ERROR -> "Bağlantı başlatılamadı"
                        ConnectionStatus.DISCONNECTED -> "Başlatmak için butona dokunun"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isConnected) EmeraldGlow else TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Uzak VPN sunucusu yok • Doğrudan cihaz içi 1 ms split motoru",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }

        if (vpnState.errorMessage != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = RoseError.copy(alpha = 0.15f)),
                    border = BorderStroke(1.dp, RoseError.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = RoseError)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = vpnState.errorMessage,
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // Live Traffic Stats Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TrafficColumn(
                        icon = Icons.Rounded.ArrowDownward,
                        tint = EmeraldGlow,
                        label = "İndirme",
                        speedText = "${formatBytes(vpnState.stats.rxBytesPerSec)}/sn",
                        totalText = "Toplam ${formatBytes(vpnState.stats.rxBytes)}"
                    )
                    TrafficColumn(
                        icon = Icons.Rounded.ArrowUpward,
                        tint = SkyAccent,
                        label = "Yükleme",
                        speedText = "${formatBytes(vpnState.stats.txBytesPerSec)}/sn",
                        totalText = "Toplam ${formatBytes(vpnState.stats.txBytes)}"
                    )
                }
            }
        }

        // Active Profile & DNS Summary
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenProfiles),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = EmeraldPrimary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (settings.separateMobileProfile) {
                                    "Aktif DPI Profili (Wi-Fi / Mobil Otomatik)"
                                } else {
                                    "Aktif DPI Profili"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(activeProfile.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Text("Değiştir", color = SkyAccent, style = MaterialTheme.typography.labelMedium)
                    }
                    HorizontalDivider(color = BorderSubtle)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Dns, contentDescription = null, tint = SkyAccent)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("DNS Koruması", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Text(
                                text = if (settings.dohEnabled) {
                                    if (activeDns.isCustom) "Özel DoH • ${settings.customDohUrl.ifBlank { "1.1.1.1" }}"
                                    else "${activeDns.name} • Şifreli DoH"
                                } else {
                                    "${activeDns.fallbackPlainIp} (Standart)"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Live Access & Ping Diagnostics Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, tint = EmeraldGlow)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Canlı Erişim & Ping Testi", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = if (isConnected) "Aktif OpenDPI tüneli üzerinden ölçer" else "Doğrudan ağ bağlantısı üzerinden ölçer",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customSite,
                            onValueChange = { customSite = it },
                            placeholder = { Text("İsteğe bağlı site (ör. x.com)", fontSize = 13.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onRunLiveAccessTest(customSite) },
                            enabled = !isRunningDiagnostics,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            if (isRunningDiagnostics) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = DeepBackground
                                )
                            } else {
                                Text("Test Et", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (diagnosticResults.isNotEmpty()) {
                        HorizontalDivider(color = BorderSubtle)
                        diagnosticResults.forEach { res ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SurfaceCardVariant)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    when {
                                        res.isTesting -> CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = SkyAccent
                                        )
                                        res.reachable -> Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldGlow,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        else -> Icon(
                                            Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = RoseError,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(res.name, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                }
                                Text(
                                    text = when {
                                        res.isTesting -> "Ölçülüyor..."
                                        res.reachable -> "${res.latencyMs} ms"
                                        else -> "Erişilemedi"
                                    },
                                    color = when {
                                        res.isTesting -> TextSecondary
                                        res.reachable -> EmeraldGlow
                                        else -> RoseError
                                    },
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Auto-Test Button
        item {
            OutlinedButton(
                onClick = onStartAutoTest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.6f))
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = SkyAccent)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Ağım İçin En İyi Profili Otomatik Bul",
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun NetworkBadge(kind: NetworkKind) {
    val icon = if (kind == NetworkKind.WIFI) Icons.Rounded.Wifi else Icons.Rounded.CellTower
    Surface(
        color = SkyAccent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(kind.label, color = SkyAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StatusChip(status: ConnectionStatus) {
    val (bg, fg, label) = when (status) {
        ConnectionStatus.CONNECTED -> Triple(EmeraldPrimary.copy(alpha = 0.18f), EmeraldGlow, "AKTİF")
        ConnectionStatus.CONNECTING -> Triple(AmberWarning.copy(alpha = 0.18f), AmberWarning, "BAĞLANIYOR")
        ConnectionStatus.STOPPING -> Triple(AmberWarning.copy(alpha = 0.18f), AmberWarning, "DURDURULUYOR")
        ConnectionStatus.ERROR -> Triple(RoseError.copy(alpha = 0.18f), RoseError, "HATA")
        ConnectionStatus.DISCONNECTED -> Triple(SurfaceCardVariant, TextSecondary, "KAPALI")
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun TrafficColumn(
    icon: ImageVector,
    tint: Color,
    label: String,
    speedText: String,
    totalText: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(speedText, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(totalText, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    }
}

@Composable
private fun ProfilesScreen(
    settings: AppSettings,
    testResults: List<ProfileTestResult>,
    isTesting: Boolean,
    onSelectProfile: (String) -> Unit,
    onSeparateMobileToggle: (Boolean) -> Unit,
    onSelectMobileProfile: (String) -> Unit,
    onUpdateCustomArgs: (String) -> Unit,
    onRunAutoTest: () -> Unit
) {
    var customDraft by remember(settings.customProfileArgs) { mutableStateOf(settings.customProfileArgs) }
    var editingMobileTarget by remember { mutableStateOf(false) }

    val activeSelectionId = if (settings.separateMobileProfile && editingMobileTarget) {
        settings.mobileProfileId
    } else {
        settings.selectedProfileId
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("DPI Bypass Profilleri", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text(
                text = "İnternet sağlayıcınıza (Türk Telekom, Superonline, Vodafone, TurkNet vb.) uygun profili seçin veya otomatik test edin.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Auto-tester card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceCardVariant),
                border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = SkyAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Otomatik Ağ Testi", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "Tüm hazır profilleri Discord, Roblox ve genel HTTPS hedeflerinde gerçek zamanlı dener ve en hızlı çalışanı bulur.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Button(
                        onClick = onRunAutoTest,
                        enabled = !isTesting,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SkyAccent, contentColor = DeepBackground),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = DeepBackground,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Profiller Test Ediliyor...", fontWeight = FontWeight.Bold)
                        } else {
                            Text("Şimdi Test Et", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (testResults.isNotEmpty()) {
                        HorizontalDivider(color = BorderSubtle)
                        testResults.forEach { res ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SurfaceCard)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.profileName, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    val subtitle = when {
                                        res.isTesting -> "Test ediliyor..."
                                        res.passedCount > 0 -> "${res.passedCount}/${res.totalCount} başarılı • ort. ${res.averageLatencyMs} ms"
                                        else -> "0/${res.totalCount} başarılı"
                                    }
                                    Text(
                                        text = subtitle,
                                        color = if (res.passedCount == res.totalCount) EmeraldGlow else TextSecondary,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                if (res.isTesting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SkyAccent)
                                } else if (res.passedCount > 0) {
                                    OutlinedButton(
                                        onClick = {
                                            if (settings.separateMobileProfile && editingMobileTarget) {
                                                onSelectMobileProfile(res.profileId)
                                            } else {
                                                onSelectProfile(res.profileId)
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            if (activeSelectionId == res.profileId) "Seçili" else "Uygula",
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Per-network Wi-Fi / Mobile auto-switch card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingSwitchRow(
                        title = "Wi-Fi ve Mobil Veri İçin Ayrı Profil",
                        subtitle = "Ev Wi-Fi'sinden mobil veriye geçince profil otomatik değişir",
                        checked = settings.separateMobileProfile,
                        onCheckedChange = {
                            onSeparateMobileToggle(it)
                            if (!it) editingMobileTarget = false
                        }
                    )
                    if (settings.separateMobileProfile) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !editingMobileTarget,
                                onClick = { editingMobileTarget = false },
                                label = { Text("Wi-Fi: ${DpiProfiles.findById(settings.selectedProfileId).name.substringBefore(" (")}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = { Icon(Icons.Rounded.Wifi, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = editingMobileTarget,
                                onClick = { editingMobileTarget = true },
                                label = { Text("Mobil: ${DpiProfiles.findById(settings.mobileProfileId).name.substringBefore(" (")}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = { Icon(Icons.Rounded.CellTower, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        items(DpiProfiles.presets, key = { it.id }) { profile ->
            val selected = activeSelectionId == profile.id
            val onPick = {
                if (settings.separateMobileProfile && editingMobileTarget) {
                    onSelectMobileProfile(profile.id)
                } else {
                    onSelectProfile(profile.id)
                }
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onPick),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) EmeraldPrimary.copy(alpha = 0.14f) else SurfaceCard
                ),
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) EmeraldPrimary else BorderSubtle
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selected, onClick = onPick)
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(profile.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGlow)
                        }
                    }

                    if (profile.isCustom && selected) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = customDraft,
                            onValueChange = { customDraft = it },
                            label = { Text("ciadpi parametreleri") },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                            singleLine = false,
                            maxLines = 4
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onUpdateCustomArgs(customDraft.trim()) },
                            modifier = Modifier.align(Alignment.End),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Parametreleri Kaydet")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    settings: AppSettings,
    installedApps: List<InstalledAppItem>,
    appsLoading: Boolean,
    dnsBenchmarks: List<DnsBenchmarkResult>,
    isBenchmarkingDns: Boolean,
    batteryExempt: Boolean,
    onRefreshBattery: () -> Unit,
    onLoadApps: () -> Unit,
    onDohToggle: (Boolean) -> Unit,
    onHijackDnsToggle: (Boolean) -> Unit,
    onSelectDnsProvider: (String) -> Unit,
    onCustomDohUrlSave: (String) -> Unit,
    onRunDnsBenchmark: () -> Unit,
    onSplitModeChange: (SplitTunnelMode) -> Unit,
    onTogglePackage: (String) -> Unit,
    onSelectPopularApps: () -> Unit,
    onClearSelectedApps: () -> Unit,
    onIpv6Toggle: (Boolean) -> Unit,
    onAutoStartToggle: (Boolean) -> Unit,
    onExportConfig: () -> String,
    onImportConfig: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var searchQuery by remember { mutableStateOf("") }
    var showSystemApps by remember { mutableStateOf(false) }
    var customDohDraft by remember(settings.customDohUrl) { mutableStateOf(settings.customDohUrl) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onRefreshBattery()
    }

    LaunchedEffect(settings.splitTunnelMode) {
        if (settings.splitTunnelMode != SplitTunnelMode.ALL_APPS) {
            onLoadApps()
        }
    }

    val filteredApps = remember(installedApps, searchQuery, showSystemApps, settings.selectedPackages) {
        installedApps
            .filter { showSystemApps || !it.isSystem || settings.selectedPackages.contains(it.packageName) }
            .filter {
                searchQuery.isBlank() ||
                    it.label.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<InstalledAppItem> { settings.selectedPackages.contains(it.packageName) }
                    .thenBy { it.label.lowercase() }
            )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Yapılandırma İçe Aktar", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("OpenDPI JSON yapıştırın") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = TextPrimary)
                )
            },
            confirmButton = {
                Button(onClick = {
                    onImportConfig(importText)
                    showImportDialog = false
                    importText = ""
                }) {
                    Text("Uygula")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Ayarlar", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
        }

        // Battery Optimization Protection Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (batteryExempt) EmeraldPrimary.copy(alpha = 0.12f) else AmberWarning.copy(alpha = 0.12f)
                ),
                border = BorderStroke(1.dp, if (batteryExempt) EmeraldPrimary.copy(alpha = 0.5f) else AmberWarning.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = if (batteryExempt) EmeraldGlow else AmberWarning
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (batteryExempt) "Arka Plan Koruması Aktif" else "Pil Kısıtlaması Bağlantıyı Kesebilir",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (batteryExempt) {
                                "Android, Roblox veya Discord kullanırken OpenDPI'ı kapatmaz."
                            } else {
                                "Xiaomi/Samsung gibi cihazlarda arka planda kesilmemesi için pil kısıtlamasını kaldırın."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    if (!batteryExempt) {
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Kaldır", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // DNS Settings + Benchmark
        item {
            SectionCard(title = "Şifreli DNS (DoH) Koruması") {
                SettingSwitchRow(
                    title = "Dahili Şifreli DNS (DoH)",
                    subtitle = "İSS DNS engellemelerini ve sahte IP yönlendirmelerini tamamen aşar",
                    checked = settings.dohEnabled,
                    onCheckedChange = onDohToggle
                )
                if (settings.dohEnabled) {
                    HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                    SettingSwitchRow(
                        title = "Tüm Port 53 DNS İsteklerini Şifrele",
                        subtitle = "Kendi DNS'ini kullanan oyun ve uygulamaları da korur",
                        checked = settings.hijackAllDns,
                        onCheckedChange = onHijackDnsToggle
                    )
                }
                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("DNS Sağlayıcı", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    OutlinedButton(
                        onClick = onRunDnsBenchmark,
                        enabled = !isBenchmarkingDns,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isBenchmarkingDns) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = SkyAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ölçülüyor...", fontSize = 12.sp)
                        } else {
                            Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(14.dp), tint = SkyAccent)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("En Hızlı DNS'i Bul", fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                val latencyByProvider = remember(dnsBenchmarks) {
                    dnsBenchmarks.associateBy { it.providerId }
                }
                DnsProviders.all.forEach { provider ->
                    val chosen = settings.dnsProviderId == provider.id
                    val bench = latencyByProvider[provider.id]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectDnsProvider(provider.id) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = chosen, onClick = { onSelectDnsProvider(provider.id) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(provider.name, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(provider.subtitle, color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                        }
                        if (bench != null) {
                            Text(
                                text = if (bench.reachable) "${bench.latencyMs} ms" else "Hata",
                                color = if (bench.reachable) EmeraldGlow else RoseError,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    if (provider.isCustom && chosen) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customDohDraft,
                                onValueChange = { customDohDraft = it },
                                placeholder = { Text("https://dns.nextdns.io/...", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onCustomDohUrlSave(customDohDraft) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Kaydet")
                            }
                        }
                    }
                }
            }
        }

        // Split Tunneling with real app icons + quick chips
        item {
            SectionCard(title = "Uygulama Kapsamı (Split Tunneling)") {
                val modes = listOf(
                    Triple(SplitTunnelMode.ALL_APPS, "Tüm Uygulamalar (Önerilen)", "Cihazdaki tüm uygulama ve tarayıcılar özgür erişimden yararlanır"),
                    Triple(SplitTunnelMode.EXCLUDE_SELECTED, "Seçilenleri Hariç Tut", "Seçtiğin uygulamalar hariç her şey OpenDPI'dan geçer"),
                    Triple(SplitTunnelMode.INCLUDE_SELECTED, "Sadece Seçilen Uygulamalar", "Yalnızca işaretlediğin uygulamalar OpenDPI kullanır")
                )
                modes.forEach { (mode, title, desc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSplitModeChange(mode) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = settings.splitTunnelMode == mode, onClick = { onSplitModeChange(mode) })
                        Column {
                            Text(title, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(desc, color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (settings.splitTunnelMode != SplitTunnelMode.ALL_APPS) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Uygulama ara (Discord, Roblox, Chrome...)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = showSystemApps,
                            onClick = { showSystemApps = !showSystemApps },
                            label = { Text("Sistem Uygulamaları", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = onSelectPopularApps,
                            label = { Text("+ Discord/Roblox", fontSize = 12.sp) }
                        )
                        if (settings.selectedPackages.isNotEmpty()) {
                            FilterChip(
                                selected = false,
                                onClick = onClearSelectedApps,
                                label = { Text("Temizle", fontSize = 12.sp) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    if (appsLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = EmeraldPrimary)
                        }
                    } else {
                        Text(
                            text = "${settings.selectedPackages.size} seçili • ${filteredApps.size} uygulama listeleniyor",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldGlow
                        )
                    }
                }
            }
        }

        if (settings.splitTunnelMode != SplitTunnelMode.ALL_APPS && !appsLoading) {
            items(filteredApps, key = { it.packageName }) { app ->
                val checked = settings.selectedPackages.contains(app.packageName)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTogglePackage(app.packageName) },
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    border = BorderStroke(1.dp, if (checked) EmeraldPrimary else BorderSubtle),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { onTogglePackage(app.packageName) })
                        Spacer(modifier = Modifier.width(6.dp))
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.packageName, color = TextSecondary, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Config Export / Import
        item {
            SectionCard(title = "Yapılandırma Paylaş (JSON)") {
                Text(
                    text = "Çalışan profil ve DNS ayarlarını tek tıkla kopyalayıp arkadaşlarınla paylaşabilir veya başkasının ayarını içe aktarabilirsin.",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val json = onExportConfig()
                            clipboard.setText(AnnotatedString(json))
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dışa Aktar")
                    }
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("İçe Aktar")
                    }
                }
            }
        }

        // General Settings
        item {
            SectionCard(title = "Genel & Ağ") {
                SettingSwitchRow(
                    title = "IPv6 Desteği",
                    subtitle = "İSS IPv6 üzerinden engelleme yapıyorsa kapatılması önerilir",
                    checked = settings.ipv6Enabled,
                    onCheckedChange = onIpv6Toggle
                )
                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                SettingSwitchRow(
                    title = "Cihaz Açılınca Otomatik Başlat",
                    subtitle = "Telefon yeniden başladığında OpenDPI'ı arka planda açar",
                    checked = settings.autoStartOnBoot,
                    onCheckedChange = onAutoStartToggle
                )
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, BorderSubtle),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = SkyAccent)
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextSecondary, style = MaterialTheme.typography.labelMedium)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LogsScreen(
    logs: List<LogEntry>,
    onClear: () -> Unit,
    onCopied: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Bağlantı Günlüğü", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text("Anlık motor, ağ geçişi ve DoH DNS kayıtları", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            Row {
                IconButton(
                    onClick = {
                        val text = logs.joinToString("\n") { "[${it.timestamp}] [${it.level}] ${it.message}" }
                        clipboard.setText(AnnotatedString(text))
                        onCopied()
                    },
                    enabled = logs.isNotEmpty()
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Kopyala", tint = TextSecondary)
                }
                IconButton(onClick = onClear) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Temizle", tint = TextSecondary)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxSize(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF070C16)),
            border = BorderStroke(1.dp, BorderSubtle),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (logs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Henüz kayıt yok. OpenDPI başlatıldığında burada görünecek.", color = TextSecondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(logs.asReversed()) { entry ->
                        val levelColor = when (entry.level) {
                            "ERROR" -> RoseError
                            "WARN" -> AmberWarning
                            else -> EmeraldGlow
                        }
                        Text(
                            text = "[${entry.timestamp}] [${entry.level}] ${entry.message}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = levelColor
                        )
                    }
                }
            }
        }
    }
}

private fun formatDuration(totalSeconds: Long): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}
