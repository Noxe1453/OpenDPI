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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material3.InputChip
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
import com.opendpi.app.model.AppLanguage
import com.opendpi.app.model.AppSettings
import com.opendpi.app.model.BeforeAfterTargetResult
import com.opendpi.app.model.ConnectionStatus
import com.opendpi.app.model.DiagnosticTargetResult
import com.opendpi.app.model.DnsBenchmarkResult
import com.opendpi.app.model.DnsProviders
import com.opendpi.app.model.DpiProfiles
import com.opendpi.app.model.LogEntry
import com.opendpi.app.model.NetworkKind
import com.opendpi.app.model.ProfileTestResult
import com.opendpi.app.model.SplitTunnelMode
import com.opendpi.app.model.ThemeMode
import com.opendpi.app.ui.theme.LocalOpenDpiPalette
import com.opendpi.app.vpn.VpnRuntimeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
fun OpenDpiApp(
    viewModel: MainViewModel,
    onToggleVpn: () -> Unit,
    onStartVpn: () -> Unit = onToggleVpn
) {
    val settings by viewModel.settings.collectAsState()
    val settingsLoaded by viewModel.settingsLoaded.collectAsState()
    val vpnState by viewModel.vpnState.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val testResults by viewModel.testResults.collectAsState()
    val isTesting by viewModel.isTestingProfiles.collectAsState()
    val diagnosticResults by viewModel.diagnosticResults.collectAsState()
    val isRunningDiagnostics by viewModel.isRunningDiagnostics.collectAsState()
    val beforeAfterResults by viewModel.beforeAfterResults.collectAsState()
    val isRunningComparison by viewModel.isRunningComparison.collectAsState()
    val dnsBenchmarks by viewModel.dnsBenchmarks.collectAsState()
    val isBenchmarkingDns by viewModel.isBenchmarkingDns.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val appsLoading by viewModel.appsLoading.collectAsState()
    val batteryExempt by viewModel.batteryExempt.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()

    val palette = LocalOpenDpiPalette.current

    if (!settingsLoaded) {
        Box(modifier = Modifier.fillMaxSize().background(palette.background))
        return
    }

    if (!settings.onboardingCompleted) {
        OnboardingScreen(
            settings = settings,
            batteryExempt = batteryExempt,
            testResults = testResults,
            isTestingProfiles = isTesting,
            onLanguageChange = viewModel::setAppLanguage,
            onRunAutoTest = viewModel::runProfileAutoTest,
            onSelectProfile = viewModel::selectProfile,
            onFinish = { startImmediately ->
                val best = testResults.firstOrNull { !it.isTesting && it.passedCount > 0 }
                if (best != null) {
                    viewModel.selectProfile(best.profileId)
                }
                viewModel.setOnboardingCompleted(true)
                if (startImmediately) {
                    onStartVpn()
                }
            }
        )
        return
    }

    val strings = remember(settings.appLanguage) { StringsProvider.forLanguage(settings.appLanguage) }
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
    val tabs = remember(strings) {
        listOf(
            NavTab(strings.tabHome, Icons.Rounded.Shield),
            NavTab(strings.tabProfiles, Icons.Rounded.Tune),
            NavTab(strings.tabSettings, Icons.Rounded.Settings),
            NavTab(strings.tabLogs, Icons.Rounded.Terminal)
        )
    }

    Scaffold(
        containerColor = palette.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = palette.surfaceCard,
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
                    strings = strings,
                    vpnState = vpnState,
                    settings = settings,
                    isTesting = isTesting,
                    diagnosticResults = diagnosticResults,
                    isRunningDiagnostics = isRunningDiagnostics,
                    beforeAfterResults = beforeAfterResults,
                    isRunningComparison = isRunningComparison,
                    onToggleVpn = onToggleVpn,
                    onOpenProfiles = { selectedTab = 1 },
                    onStartAutoTest = {
                        selectedTab = 1
                        viewModel.runProfileAutoTest()
                    },
                    onRunLiveAccessTest = viewModel::runLiveAccessTest,
                    onRunBeforeAfter = viewModel::runBeforeAfterComparison
                )
                1 -> ProfilesScreen(
                    strings = strings,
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
                    strings = strings,
                    settings = settings,
                    vpnState = vpnState,
                    installedApps = installedApps,
                    appsLoading = appsLoading,
                    dnsBenchmarks = dnsBenchmarks,
                    isBenchmarkingDns = isBenchmarkingDns,
                    batteryExempt = batteryExempt,
                    onRefreshBattery = viewModel::refreshBatteryExemption,
                    onLoadApps = viewModel::loadInstalledAppsIfNeeded,
                    onThemeChange = viewModel::setThemeMode,
                    onLanguageChange = viewModel::setAppLanguage,
                    onAdBlockToggle = viewModel::setAdBlockEnabled,
                    onAddCustomBlockedDomain = viewModel::addCustomBlockedDomain,
                    onRemoveCustomBlockedDomain = viewModel::removeCustomBlockedDomain,
                    onAddExcludedDomain = viewModel::addExcludedDomain,
                    onRemoveExcludedDomain = viewModel::removeExcludedDomain,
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
                    onReopenOnboarding = { viewModel.setOnboardingCompleted(false) },
                    onExportConfig = {
                        val json = viewModel.exportConfigJson()
                        uiScope.launch { snackbarHostState.showSnackbar("JSON panoya kopyalandı.") }
                        json
                    },
                    onImportConfig = viewModel::importConfigJson
                )
                3 -> LogsScreen(
                    strings = strings,
                    logs = logs,
                    onClear = viewModel::clearLogs,
                    onCopied = {
                        uiScope.launch { snackbarHostState.showSnackbar("Log panoya kopyalandı.") }
                    }
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    strings: AppStrings,
    vpnState: VpnRuntimeState,
    settings: AppSettings,
    isTesting: Boolean,
    diagnosticResults: List<DiagnosticTargetResult>,
    isRunningDiagnostics: Boolean,
    beforeAfterResults: List<BeforeAfterTargetResult>,
    isRunningComparison: Boolean,
    onToggleVpn: () -> Unit,
    onOpenProfiles: () -> Unit,
    onStartAutoTest: () -> Unit,
    onRunLiveAccessTest: (String) -> Unit,
    onRunBeforeAfter: () -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    val isConnected = vpnState.status == ConnectionStatus.CONNECTED
    val isBusy = vpnState.status == ConnectionStatus.CONNECTING ||
        vpnState.status == ConnectionStatus.STOPPING

    var customSite by remember { mutableStateOf("") }
    var compareMode by remember { mutableStateOf(false) }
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
            ConnectionStatus.CONNECTED -> palette.emeraldPrimary
            ConnectionStatus.CONNECTING, ConnectionStatus.STOPPING -> palette.amberWarning
            ConnectionStatus.ERROR -> palette.roseError
            ConnectionStatus.DISCONNECTED -> palette.skyAccent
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
                        color = palette.textPrimary
                    )
                    Text(
                        text = strings.appTagline,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isConnected) {
                        NetworkBadge(kind = vpnState.networkKind)
                    }
                    StatusChip(status = vpnState.status, strings = strings)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(224.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(198.dp)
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
                        .size(160.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isTesting, onClick = onToggleVpn),
                    shape = CircleShape,
                    color = if (isConnected) palette.emeraldContainer else palette.surfaceCard,
                    border = BorderStroke(3.dp, ringColor),
                    shadowElevation = 10.dp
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
                                contentDescription = if (isConnected) strings.btnStop else strings.btnStart,
                                tint = if (isConnected) palette.emeraldGlow else palette.textPrimary,
                                modifier = Modifier.size(54.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when (vpnState.status) {
                                ConnectionStatus.CONNECTED -> strings.btnStop
                                ConnectionStatus.CONNECTING -> strings.btnConnecting
                                ConnectionStatus.STOPPING -> strings.btnStopping
                                else -> strings.btnStart
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            letterSpacing = 1.sp,
                            color = if (isConnected) palette.emeraldGlow else palette.textPrimary
                        )
                    }
                }
            }
        }

        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when (vpnState.status) {
                        ConnectionStatus.CONNECTED -> "${strings.stateConnectedPrefix} • ${formatDuration(elapsedSeconds)}"
                        ConnectionStatus.CONNECTING -> strings.stateConnecting
                        ConnectionStatus.STOPPING -> strings.stateStopping
                        ConnectionStatus.ERROR -> strings.stateError
                        ConnectionStatus.DISCONNECTED -> strings.stateDisconnected
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isConnected) palette.emeraldGlow else palette.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.zeroServerNote,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                if (isConnected && settings.adBlockEnabled && settings.dohEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = palette.emeraldPrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, palette.emeraldPrimary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = palette.emeraldGlow, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${vpnState.blockedAdsCount} ${strings.adsBlockedSuffix}",
                                color = palette.emeraldGlow,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (vpnState.errorMessage != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = palette.roseError.copy(alpha = 0.14f)),
                    border = BorderStroke(1.dp, palette.roseError.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = palette.roseError)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = vpnState.errorMessage,
                            color = palette.textPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // Live Traffic Stats
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                border = BorderStroke(1.dp, palette.borderSubtle),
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
                        tint = palette.emeraldGlow,
                        label = strings.download,
                        speedText = "${formatBytes(vpnState.stats.rxBytesPerSec)}/s",
                        totalText = "${strings.total} ${formatBytes(vpnState.stats.rxBytes)}"
                    )
                    TrafficColumn(
                        icon = Icons.Rounded.ArrowUpward,
                        tint = palette.skyAccent,
                        label = strings.upload,
                        speedText = "${formatBytes(vpnState.stats.txBytesPerSec)}/s",
                        totalText = "${strings.total} ${formatBytes(vpnState.stats.txBytes)}"
                    )
                }
            }
        }

        // Active Profile & DNS
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenProfiles),
                colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                border = BorderStroke(1.dp, palette.borderSubtle),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = palette.emeraldPrimary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (settings.separateMobileProfile) strings.activeProfileAutoLabel else strings.activeProfileLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary
                            )
                            Text(activeProfile.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        }
                        Text(strings.change, color = palette.skyAccent, style = MaterialTheme.typography.labelMedium)
                    }
                    HorizontalDivider(color = palette.borderSubtle)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Dns, contentDescription = null, tint = palette.skyAccent)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(strings.dnsProtection, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                            Text(
                                text = if (settings.dohEnabled) {
                                    if (activeDns.isCustom) "DoH • ${settings.customDohUrl.ifBlank { "1.1.1.1" }}"
                                    else "${activeDns.name} • DoH"
                                } else {
                                    activeDns.fallbackPlainIp
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Diagnostics Card: Live Access Test + Before/After Comparison
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                border = BorderStroke(1.dp, palette.borderSubtle),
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
                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, tint = palette.emeraldGlow)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.diagnosticsTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !compareMode,
                            onClick = { compareMode = false },
                            label = { Text(strings.diagnosticsLiveMode, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = compareMode,
                            onClick = { compareMode = true },
                            label = { Text(strings.diagnosticsCompareMode, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!compareMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customSite,
                                onValueChange = { customSite = it },
                                placeholder = { Text(strings.customSitePlaceholder, fontSize = 13.sp) },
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
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(strings.testNow, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (diagnosticResults.isNotEmpty()) {
                            HorizontalDivider(color = palette.borderSubtle)
                            diagnosticResults.forEach { res ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.surfaceCardVariant)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        when {
                                            res.isTesting -> CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = palette.skyAccent
                                            )
                                            res.reachable -> Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = palette.emeraldGlow,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            else -> Icon(
                                                Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = palette.roseError,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(res.name, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    }
                                    Text(
                                        text = when {
                                            res.isTesting -> strings.measuringText
                                            res.reachable -> "${res.latencyMs} ms"
                                            else -> strings.blockedText
                                        },
                                        color = when {
                                            res.isTesting -> palette.textSecondary
                                            res.reachable -> palette.emeraldGlow
                                            else -> palette.roseError
                                        },
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = onRunBeforeAfter,
                            enabled = !isRunningComparison,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isRunningComparison) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.measuringText, fontWeight = FontWeight.Bold)
                            } else {
                                Text(strings.compareBeforeAfter, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (beforeAfterResults.isNotEmpty()) {
                            HorizontalDivider(color = palette.borderSubtle)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Hedef", color = palette.textSecondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1.2f))
                                Text(strings.directHeader, color = palette.textSecondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                                Text(strings.openDpiHeader, color = palette.emeraldGlow, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            }
                            beforeAfterResults.forEach { res ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.surfaceCardVariant)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(res.name, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1.2f))
                                    Text(
                                        text = when {
                                            res.isTesting -> "..."
                                            res.directReachable -> "${res.directLatencyMs} ms"
                                            else -> strings.blockedText
                                        },
                                        color = if (res.directReachable) palette.textSecondary else palette.roseError,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = when {
                                            res.isTesting -> "..."
                                            res.bypassReachable -> "${res.bypassLatencyMs} ms"
                                            else -> strings.blockedText
                                        },
                                        color = if (res.bypassReachable) palette.emeraldGlow else palette.roseError,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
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
                border = BorderStroke(1.dp, palette.skyAccent.copy(alpha = 0.6f))
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = palette.skyAccent)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.findBestProfileBtn,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun NetworkBadge(kind: NetworkKind) {
    val palette = LocalOpenDpiPalette.current
    val icon = if (kind == NetworkKind.WIFI) Icons.Rounded.Wifi else Icons.Rounded.CellTower
    Surface(
        color = palette.skyAccent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, palette.skyAccent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = palette.skyAccent, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(kind.label, color = palette.skyAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StatusChip(status: ConnectionStatus, strings: AppStrings) {
    val palette = LocalOpenDpiPalette.current
    val (bg, fg, label) = when (status) {
        ConnectionStatus.CONNECTED -> Triple(palette.emeraldPrimary.copy(alpha = 0.18f), palette.emeraldGlow, strings.statusActive)
        ConnectionStatus.CONNECTING -> Triple(palette.amberWarning.copy(alpha = 0.18f), palette.amberWarning, strings.statusConnecting)
        ConnectionStatus.STOPPING -> Triple(palette.amberWarning.copy(alpha = 0.18f), palette.amberWarning, strings.statusStopping)
        ConnectionStatus.ERROR -> Triple(palette.roseError.copy(alpha = 0.18f), palette.roseError, strings.statusError)
        ConnectionStatus.DISCONNECTED -> Triple(palette.surfaceCardVariant, palette.textSecondary, strings.statusOff)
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
    val palette = LocalOpenDpiPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(speedText, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Text(totalText, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
    }
}

@Composable
private fun ProfilesScreen(
    strings: AppStrings,
    settings: AppSettings,
    testResults: List<ProfileTestResult>,
    isTesting: Boolean,
    onSelectProfile: (String) -> Unit,
    onSeparateMobileToggle: (Boolean) -> Unit,
    onSelectMobileProfile: (String) -> Unit,
    onUpdateCustomArgs: (String) -> Unit,
    onRunAutoTest: () -> Unit
) {
    val palette = LocalOpenDpiPalette.current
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
            Text(strings.profilesTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
            Text(strings.profilesDesc, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }

        // Auto-tester card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = palette.surfaceCardVariant),
                border = BorderStroke(1.dp, palette.skyAccent.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = palette.skyAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.autoTestTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                    Text(strings.autoTestDesc, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    Button(
                        onClick = onRunAutoTest,
                        enabled = !isTesting,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.skyAccent, contentColor = palette.background),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = palette.background, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.testingProfiles, fontWeight = FontWeight.Bold)
                        } else {
                            Text(strings.runAutoTestNow, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (testResults.isNotEmpty()) {
                        HorizontalDivider(color = palette.borderSubtle)
                        testResults.forEach { res ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surfaceCard)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.profileName, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    val subtitle = when {
                                        res.isTesting -> strings.measuringText
                                        res.passedCount > 0 -> "${res.passedCount}/${res.totalCount} • ${res.averageLatencyMs} ms"
                                        else -> "0/${res.totalCount}"
                                    }
                                    Text(
                                        text = subtitle,
                                        color = if (res.passedCount == res.totalCount) palette.emeraldGlow else palette.textSecondary,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                if (res.isTesting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.skyAccent)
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
                                            if (activeSelectionId == res.profileId) strings.selected else strings.apply,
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

        // Per-network Wi-Fi / Mobile auto-switch
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                border = BorderStroke(1.dp, palette.borderSubtle),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingSwitchRow(
                        title = strings.separateMobileTitle,
                        subtitle = strings.separateMobileDesc,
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
                    containerColor = if (selected) palette.emeraldPrimary.copy(alpha = 0.14f) else palette.surfaceCard
                ),
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) palette.emeraldPrimary else palette.borderSubtle
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selected, onClick = onPick)
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(profile.subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.emeraldGlow)
                        }
                    }

                    if (profile.isCustom && selected) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = customDraft,
                            onValueChange = { customDraft = it },
                            label = { Text("ciadpi") },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
                            singleLine = false,
                            maxLines = 4
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onUpdateCustomArgs(customDraft.trim()) },
                            modifier = Modifier.align(Alignment.End),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(strings.saveParams)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsScreen(
    strings: AppStrings,
    settings: AppSettings,
    vpnState: VpnRuntimeState,
    installedApps: List<InstalledAppItem>,
    appsLoading: Boolean,
    dnsBenchmarks: List<DnsBenchmarkResult>,
    isBenchmarkingDns: Boolean,
    batteryExempt: Boolean,
    onRefreshBattery: () -> Unit,
    onLoadApps: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onAdBlockToggle: (Boolean) -> Unit,
    onAddCustomBlockedDomain: (String) -> Unit,
    onRemoveCustomBlockedDomain: (String) -> Unit,
    onAddExcludedDomain: (String) -> Unit,
    onRemoveExcludedDomain: (String) -> Unit,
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
    onReopenOnboarding: () -> Unit,
    onExportConfig: () -> String,
    onImportConfig: (String) -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var searchQuery by remember { mutableStateOf("") }
    var showSystemApps by remember { mutableStateOf(false) }
    var customDohDraft by remember(settings.customDohUrl) { mutableStateOf(settings.customDohUrl) }
    var newExcludedDomain by remember { mutableStateOf("") }
    var newBlockedDomain by remember { mutableStateOf("") }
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
            containerColor = palette.surfaceCard,
            title = { Text(strings.importBtn, color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("OpenDPI JSON") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary)
                )
            },
            confirmButton = {
                Button(onClick = {
                    onImportConfig(importText)
                    showImportDialog = false
                    importText = ""
                }) {
                    Text(strings.apply)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("İptal / Cancel")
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
            Text(strings.settingsTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
        }

        // Appearance & Language
        item {
            SectionCard(title = strings.appearanceLangTitle) {
                Text(strings.themeLabel, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { onThemeChange(ThemeMode.DARK) },
                        label = { Text(strings.themeDark, fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeChange(ThemeMode.LIGHT) },
                        label = { Text(strings.themeLight, fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeChange(ThemeMode.SYSTEM) },
                        label = { Text(strings.themeSystem, fontSize = 12.sp) }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(strings.languageLabel, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.appLanguage == AppLanguage.TR,
                        onClick = { onLanguageChange(AppLanguage.TR) },
                        label = { Text("Türkçe", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = settings.appLanguage == AppLanguage.EN,
                        onClick = { onLanguageChange(AppLanguage.EN) },
                        label = { Text("English", fontSize = 12.sp) }
                    )
                }
            }
        }

        // Battery Optimization Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (batteryExempt) palette.emeraldPrimary.copy(alpha = 0.12f) else palette.amberWarning.copy(alpha = 0.12f)
                ),
                border = BorderStroke(1.dp, if (batteryExempt) palette.emeraldPrimary.copy(alpha = 0.5f) else palette.amberWarning.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = if (batteryExempt) palette.emeraldGlow else palette.amberWarning
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (batteryExempt) strings.batteryActiveTitle else strings.batteryWarnTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (batteryExempt) strings.batteryActiveDesc else strings.batteryWarnDesc,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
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
                            Text(strings.removeLimit, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Zero-Latency DNS AdBlocker
        item {
            SectionCard(title = strings.adBlockTitle) {
                SettingSwitchRow(
                    title = strings.adBlockToggleTitle,
                    subtitle = strings.adBlockToggleDesc,
                    checked = settings.adBlockEnabled,
                    onCheckedChange = onAdBlockToggle
                )
                if (settings.adBlockEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${vpnState.blockedAdsCount} ${strings.adsBlockedSuffix}",
                        color = palette.emeraldGlow,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newBlockedDomain,
                            onValueChange = { newBlockedDomain = it },
                            placeholder = { Text(strings.addDomainPlaceholder, fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newBlockedDomain.isNotBlank()) {
                                    onAddCustomBlockedDomain(newBlockedDomain)
                                    newBlockedDomain = ""
                                }
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(strings.addBtn)
                        }
                    }
                    if (settings.customBlockedDomains.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            settings.customBlockedDomains.sorted().forEach { domain ->
                                InputChip(
                                    selected = false,
                                    onClick = { onRemoveCustomBlockedDomain(domain) },
                                    label = { Text(domain, fontSize = 12.sp) },
                                    trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Excluded Domains (DPI Bypass Whitelist)
        item {
            SectionCard(title = strings.excludedDomainsTitle) {
                Text(strings.excludedDomainsDesc, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newExcludedDomain,
                        onValueChange = { newExcludedDomain = it },
                        placeholder = { Text("banka.com.tr", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newExcludedDomain.isNotBlank()) {
                                onAddExcludedDomain(newExcludedDomain)
                                newExcludedDomain = ""
                            }
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(strings.addBtn)
                    }
                }
                if (settings.excludedDomains.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        settings.excludedDomains.sorted().forEach { domain ->
                            InputChip(
                                selected = false,
                                onClick = { onRemoveExcludedDomain(domain) },
                                label = { Text(domain, fontSize = 12.sp) },
                                trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                    }
                }
            }
        }

        // DNS Settings + Benchmark
        item {
            SectionCard(title = strings.dnsSectionTitle) {
                SettingSwitchRow(
                    title = strings.dohToggleTitle,
                    subtitle = strings.dohToggleDesc,
                    checked = settings.dohEnabled,
                    onCheckedChange = onDohToggle
                )
                if (settings.dohEnabled) {
                    HorizontalDivider(color = palette.borderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                    SettingSwitchRow(
                        title = strings.hijackDnsTitle,
                        subtitle = strings.hijackDnsDesc,
                        checked = settings.hijackAllDns,
                        onCheckedChange = onHijackDnsToggle
                    )
                }
                HorizontalDivider(color = palette.borderSubtle, modifier = Modifier.padding(vertical = 8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.dnsProviderLabel, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    OutlinedButton(
                        onClick = onRunDnsBenchmark,
                        enabled = !isBenchmarkingDns,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isBenchmarkingDns) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = palette.skyAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.measuringText, fontSize = 12.sp)
                        } else {
                            Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(14.dp), tint = palette.skyAccent)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.findFastestDns, fontSize = 12.sp)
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
                            Text(provider.name, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(provider.subtitle, color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
                        }
                        if (bench != null) {
                            Text(
                                text = if (bench.reachable) "${bench.latencyMs} ms" else "Err",
                                color = if (bench.reachable) palette.emeraldGlow else palette.roseError,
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
                                Text("OK")
                            }
                        }
                    }
                }
            }
        }

        // Split Tunneling
        item {
            SectionCard(title = strings.splitSectionTitle) {
                val modes = listOf(
                    Triple(SplitTunnelMode.ALL_APPS, strings.allAppsTitle, strings.allAppsDesc),
                    Triple(SplitTunnelMode.EXCLUDE_SELECTED, strings.excludeAppsTitle, strings.excludeAppsDesc),
                    Triple(SplitTunnelMode.INCLUDE_SELECTED, strings.includeAppsTitle, strings.includeAppsDesc)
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
                            Text(title, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(desc, color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (settings.splitTunnelMode != SplitTunnelMode.ALL_APPS) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchAppsPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = showSystemApps,
                            onClick = { showSystemApps = !showSystemApps },
                            label = { Text(strings.systemAppsChip, fontSize = 12.sp) }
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
                                label = { Text(strings.clearChip, fontSize = 12.sp) }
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
                            CircularProgressIndicator(color = palette.emeraldPrimary)
                        }
                    } else {
                        Text(
                            text = "${settings.selectedPackages.size} / ${filteredApps.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.emeraldGlow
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
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                    border = BorderStroke(1.dp, if (checked) palette.emeraldPrimary else palette.borderSubtle),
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
                            Text(app.label, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.packageName, color = palette.textSecondary, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Config Export / Import
        item {
            SectionCard(title = strings.configShareTitle) {
                Text(strings.configShareDesc, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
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
                        Text(strings.exportBtn)
                    }
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.importBtn)
                    }
                }
            }
        }

        // General Settings
        item {
            SectionCard(title = strings.generalSectionTitle) {
                SettingSwitchRow(
                    title = strings.ipv6Title,
                    subtitle = strings.ipv6Desc,
                    checked = settings.ipv6Enabled,
                    onCheckedChange = onIpv6Toggle
                )
                HorizontalDivider(color = palette.borderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                SettingSwitchRow(
                    title = strings.bootStartTitle,
                    subtitle = strings.bootStartDesc,
                    checked = settings.autoStartOnBoot,
                    onCheckedChange = onAutoStartToggle
                )
                HorizontalDivider(color = palette.borderSubtle, modifier = Modifier.padding(vertical = 8.dp))
                OutlinedButton(
                    onClick = onReopenOnboarding,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (settings.appLanguage == AppLanguage.TR) "Kurulum Sihirbazını Tekrar Aç"
                        else "Re-open Setup Wizard"
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    val palette = LocalOpenDpiPalette.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
        border = BorderStroke(1.dp, palette.borderSubtle),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.skyAccent)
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
    val palette = LocalOpenDpiPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LogsScreen(
    strings: AppStrings,
    logs: List<LogEntry>,
    onClear: () -> Unit,
    onCopied: () -> Unit
) {
    val palette = LocalOpenDpiPalette.current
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
                Text(strings.logsTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                Text(strings.logsDesc, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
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
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = palette.textSecondary)
                }
                IconButton(onClick = onClear) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear", tint = palette.textSecondary)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxSize(),
            colors = CardDefaults.cardColors(containerColor = palette.logBackground),
            border = BorderStroke(1.dp, palette.borderSubtle),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (logs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(strings.logsEmpty, color = Color(0xFF94A3B8))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(logs.asReversed()) { entry ->
                        val levelColor = when (entry.level) {
                            "ERROR" -> Color(0xFFF87171)
                            "WARN" -> Color(0xFFFBBF24)
                            else -> Color(0xFF34D399)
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
