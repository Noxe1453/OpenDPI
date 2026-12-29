package com.opendpi.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.opendpi.app.ui.components.AmoledSection
import com.opendpi.app.ui.components.AppleSprings
import com.opendpi.app.ui.components.applePressFeedback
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

    // Pure AMOLED canvas with content scrolling smoothly underneath the floating glass tab bar (Apple §12)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(animationSpec = AppleSprings.crisp()) togetherWith
                    fadeOut(animationSpec = AppleSprings.crisp())
            },
            modifier = Modifier.fillMaxSize(),
            label = "tabTransition"
        ) { tabIndex ->
            when (tabIndex) {
                0 -> ConnectScreen(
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
                else -> LogsScreen(
                    strings = strings,
                    logs = logs,
                    onClear = viewModel::clearLogs,
                    onCopied = {
                        uiScope.launch { snackbarHostState.showSnackbar("Log panoya kopyalandı.") }
                    }
                )
            }
        }

        // Scroll-edge fade mask instead of a hard opaque divider (Apple HIG §12)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(112.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.background.copy(alpha = 0.85f),
                            palette.background
                        )
                    )
                )
        )

        // Snackbar floating cleanly above the glass tab bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
        )

        // Translucent floating capsule tab bar (Apple §12 + §1 instant press)
        FloatingAppleTabBar(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun FloatingAppleTabBar(
    tabs: List<NavTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalOpenDpiPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = palette.chromeGlass,
        border = BorderStroke(0.75.dp, palette.hairline),
        shadowElevation = if (palette.isDark) 0.dp else 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selectedIndex
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        palette.emeraldPrimary.copy(alpha = if (palette.isDark) 0.16f else 0.14f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = AppleSprings.crisp(),
                    label = "tabPillColor"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) palette.emeraldGlow else palette.textSecondary,
                    animationSpec = AppleSprings.crisp(),
                    label = "tabContentColor"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(pillColor)
                        .applePressFeedback(
                            pressedScale = 0.94f,
                            hapticOnPress = true,
                            onClick = { onSelect(index) }
                        )
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = tab.label,
                        color = contentColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectScreen(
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
    val haptic = LocalHapticFeedback.current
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
            ConnectionStatus.DISCONNECTED -> palette.borderSubtle
        },
        animationSpec = AppleSprings.smooth(),
        label = "ringColor"
    )

    val auraAlpha by animateFloatAsState(
        targetValue = if (isConnected) 0.34f else if (isBusy) 0.24f else 0.0f,
        animationSpec = AppleSprings.smooth(),
        label = "auraAlpha"
    )

    val orbInnerColor by animateColorAsState(
        targetValue = if (isConnected) palette.emeraldContainer else palette.surfaceCard,
        animationSpec = AppleSprings.smooth(),
        label = "orbInnerColor"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 116.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Clean Apple-style header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "OpenDPI",
                        style = MaterialTheme.typography.displaySmall,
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

        // Tactile AMOLED Hero Power Orb (Instant pointer-down spring + synchronous haptic)
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(236.dp)
            ) {
                // Restrained OLED emerald radial halo (only materializes when active/connecting)
                Box(
                    modifier = Modifier
                        .size(236.dp)
                        .graphicsLayer { alpha = auraAlpha }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    ringColor,
                                    ringColor.copy(alpha = 0.18f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Surface(
                    modifier = Modifier
                        .size(172.dp)
                        .applePressFeedback(
                            pressedScale = 0.93f,
                            enabled = !isTesting,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleVpn()
                            }
                        ),
                    shape = CircleShape,
                    color = orbInnerColor,
                    border = BorderStroke(if (isConnected) 2.5.dp else 1.25.dp, ringColor),
                    shadowElevation = 0.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(44.dp),
                                color = ringColor,
                                strokeWidth = 3.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = if (isConnected) strings.btnStop else strings.btnStart,
                                tint = if (isConnected) palette.emeraldGlow else palette.textPrimary,
                                modifier = Modifier.size(54.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = when (vpnState.status) {
                                ConnectionStatus.CONNECTED -> strings.btnStop
                                ConnectionStatus.CONNECTING -> strings.btnConnecting
                                ConnectionStatus.STOPPING -> strings.btnStopping
                                else -> strings.btnStart
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            color = if (isConnected) palette.emeraldGlow else palette.textSecondary
                        )
                    }
                }
            }
        }

        // Status & tabular duration readout
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isConnected) {
                    Text(
                        text = formatDuration(elapsedSeconds),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.emeraldGlow
                    )
                }
                Text(
                    text = when (vpnState.status) {
                        ConnectionStatus.CONNECTED -> strings.stateConnectedPrefix
                        ConnectionStatus.CONNECTING -> strings.stateConnecting
                        ConnectionStatus.STOPPING -> strings.stateStopping
                        ConnectionStatus.ERROR -> strings.stateError
                        ConnectionStatus.DISCONNECTED -> strings.stateDisconnected
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = strings.zeroServerNote,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                if (isConnected && settings.adBlockEnabled && settings.dohEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = palette.surfaceCard,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.75.dp, palette.emeraldPrimary.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = palette.emeraldGlow, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${vpnState.blockedAdsCount} ${strings.adsBlockedSuffix}",
                                color = palette.emeraldGlow,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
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
                    border = BorderStroke(0.75.dp, palette.roseError.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(18.dp)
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

        // Live Traffic Telemetry (tabular numerals so speeds never jump horizontally)
        item {
            AmoledSection {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TrafficColumn(
                        icon = Icons.Rounded.ArrowDownward,
                        tint = palette.emeraldGlow,
                        label = strings.download,
                        speedText = "${formatBytes(vpnState.stats.rxBytesPerSec)}/s",
                        totalText = "${strings.total} ${formatBytes(vpnState.stats.rxBytes)}"
                    )
                    Box(
                        modifier = Modifier
                            .width(0.75.dp)
                            .height(52.dp)
                            .background(palette.hairline)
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

        // Active Profile & DNS (grouped Apple inset row)
        item {
            AmoledSection(
                modifier = Modifier.applePressFeedback(
                    pressedScale = 0.98f,
                    hapticOnPress = true,
                    onClick = onOpenProfiles
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.emeraldPrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = palette.emeraldGlow, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.separateMobileProfile) strings.activeProfileAutoLabel else strings.activeProfileLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Text(activeProfile.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = strings.change, tint = palette.textTertiary)
                }
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(vertical = 12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.skyAccent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Dns, contentDescription = null, tint = palette.skyAccent, modifier = Modifier.size(19.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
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

        // Diagnostics Card: Live Access Test + Before/After Comparison
        item {
            AmoledSection(title = strings.diagnosticsTitle) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceCardVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppleSegmentButton(
                        label = strings.diagnosticsLiveMode,
                        selected = !compareMode,
                        onClick = { compareMode = false },
                        modifier = Modifier.weight(1f)
                    )
                    AppleSegmentButton(
                        label = strings.diagnosticsCompareMode,
                        selected = compareMode,
                        onClick = { compareMode = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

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
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onRunLiveAccessTest(customSite) },
                            enabled = !isRunningDiagnostics,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 15.dp),
                            modifier = Modifier.applePressFeedback(pressedScale = 0.95f)
                        ) {
                            if (isRunningDiagnostics) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text(strings.testNow, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (diagnosticResults.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            diagnosticResults.forEach { res ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.surfaceCardVariant)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = onRunBeforeAfter,
                        enabled = !isRunningComparison,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .applePressFeedback(pressedScale = 0.97f),
                        shape = RoundedCornerShape(14.dp)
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
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Hedef", color = palette.textTertiary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.2f))
                            Text(strings.directHeader.uppercase(), color = palette.textTertiary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                            Text(strings.openDpiHeader.uppercase(), color = palette.emeraldGlow, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            beforeAfterResults.forEach { res ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.surfaceCardVariant)
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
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
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = when {
                                            res.isTesting -> "..."
                                            res.bypassReachable -> "${res.bypassLatencyMs} ms"
                                            else -> strings.blockedText
                                        },
                                        color = if (res.bypassReachable) palette.emeraldGlow else palette.roseError,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Auto-Test Action Pill
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .applePressFeedback(
                        pressedScale = 0.97f,
                        hapticOnPress = true,
                        onClick = onStartAutoTest
                    ),
                shape = RoundedCornerShape(18.dp),
                color = palette.skyAccent.copy(alpha = 0.12f),
                border = BorderStroke(0.75.dp, palette.skyAccent.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = palette.skyAccent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.findBestProfileBtn,
                        color = palette.skyAccent,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalOpenDpiPalette.current
    val bg by animateColorAsState(
        targetValue = if (selected) palette.surfaceCard else Color.Transparent,
        animationSpec = AppleSprings.crisp(),
        label = "segBg"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .applePressFeedback(pressedScale = 0.96f, hapticOnPress = true, onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) palette.textPrimary else palette.textSecondary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun NetworkBadge(kind: NetworkKind) {
    val palette = LocalOpenDpiPalette.current
    val icon = if (kind == NetworkKind.WIFI) Icons.Rounded.Wifi else Icons.Rounded.CellTower
    Surface(
        color = palette.surfaceCard,
        shape = RoundedCornerShape(50),
        border = BorderStroke(0.75.dp, palette.hairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = palette.skyAccent, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(kind.label, color = palette.textPrimary, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun StatusChip(status: ConnectionStatus, strings: AppStrings) {
    val palette = LocalOpenDpiPalette.current
    val (bg, fg, label) = when (status) {
        ConnectionStatus.CONNECTED -> Triple(palette.emeraldPrimary.copy(alpha = 0.16f), palette.emeraldGlow, strings.statusActive)
        ConnectionStatus.CONNECTING -> Triple(palette.amberWarning.copy(alpha = 0.16f), palette.amberWarning, strings.statusConnecting)
        ConnectionStatus.STOPPING -> Triple(palette.amberWarning.copy(alpha = 0.16f), palette.amberWarning, strings.statusStopping)
        ConnectionStatus.ERROR -> Triple(palette.roseError.copy(alpha = 0.16f), palette.roseError, strings.statusError)
        ConnectionStatus.DISCONNECTED -> Triple(palette.surfaceCard, palette.textSecondary, strings.statusOff)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(0.75.dp, fg.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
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
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = speedText,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = palette.textPrimary
        )
        Text(
            text = totalText,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = palette.textTertiary
        )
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
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(strings.profilesTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                Text(strings.profilesDesc, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            }
        }

        // Auto-tester card
        item {
            AmoledSection(title = strings.autoTestTitle) {
                Text(strings.autoTestDesc, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRunAutoTest,
                    enabled = !isTesting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .applePressFeedback(pressedScale = 0.97f),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.skyAccent, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.testingProfiles, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.runAutoTestNow, fontWeight = FontWeight.Bold)
                    }
                }

                if (testResults.isNotEmpty()) {
                    HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(vertical = 12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        testResults.forEach { res ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceCardVariant)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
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
                                        shape = RoundedCornerShape(10.dp)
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
            AmoledSection {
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
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surfaceCardVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppleSegmentButton(
                            label = "Wi-Fi: ${DpiProfiles.findById(settings.selectedProfileId).name.substringBefore(" (")}",
                            selected = !editingMobileTarget,
                            onClick = { editingMobileTarget = false },
                            modifier = Modifier.weight(1f)
                        )
                        AppleSegmentButton(
                            label = "Mobil: ${DpiProfiles.findById(settings.mobileProfileId).name.substringBefore(" (")}",
                            selected = editingMobileTarget,
                            onClick = { editingMobileTarget = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Grouped Apple-style preset list
        item {
            AmoledSection(title = "ISP & DPI") {
                DpiProfiles.presets.forEachIndexed { index, profile ->
                    val selected = activeSelectionId == profile.id
                    val onPick = {
                        if (settings.separateMobileProfile && editingMobileTarget) {
                            onSelectMobileProfile(profile.id)
                        } else {
                            onSelectProfile(profile.id)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) palette.emeraldPrimary.copy(alpha = 0.10f) else Color.Transparent)
                            .applePressFeedback(
                                pressedScale = 0.985f,
                                hapticOnPress = true,
                                onClick = onPick
                            )
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selected, onClick = onPick)
                            Spacer(modifier = Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(profile.subtitle, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.emeraldGlow, modifier = Modifier.size(20.dp))
                            }
                        }

                        if (profile.isCustom && selected) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = customDraft,
                                onValueChange = { customDraft = it },
                                label = { Text("ciadpi") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
                                singleLine = false,
                                maxLines = 4
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { onUpdateCustomArgs(customDraft.trim()) },
                                modifier = Modifier.align(Alignment.End),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(strings.saveParams)
                            }
                        }
                    }
                    if (index < DpiProfiles.presets.lastIndex) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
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
                    shape = RoundedCornerShape(14.dp),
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
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(strings.settingsTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
        }

        // Appearance & Language (Apple Segmented Control style)
        item {
            AmoledSection(title = strings.appearanceLangTitle) {
                Text(strings.themeLabel, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceCardVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppleSegmentButton(
                        label = "AMOLED",
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { onThemeChange(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f)
                    )
                    AppleSegmentButton(
                        label = strings.themeLight,
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeChange(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                    AppleSegmentButton(
                        label = strings.themeSystem,
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeChange(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(strings.languageLabel, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceCardVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppleSegmentButton(
                        label = "Türkçe",
                        selected = settings.appLanguage == AppLanguage.TR,
                        onClick = { onLanguageChange(AppLanguage.TR) },
                        modifier = Modifier.weight(1f)
                    )
                    AppleSegmentButton(
                        label = "English",
                        selected = settings.appLanguage == AppLanguage.EN,
                        onClick = { onLanguageChange(AppLanguage.EN) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Battery Optimization Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = palette.surfaceCard
                ),
                border = BorderStroke(
                    0.75.dp,
                    if (batteryExempt) palette.emeraldPrimary.copy(alpha = 0.5f) else palette.amberWarning.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                (if (batteryExempt) palette.emeraldPrimary else palette.amberWarning).copy(alpha = 0.14f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = if (batteryExempt) palette.emeraldGlow else palette.amberWarning
                        )
                    }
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
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.removeLimit, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Zero-Latency DNS AdBlocker
        item {
            AmoledSection(title = strings.adBlockTitle) {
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
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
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
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newBlockedDomain.isNotBlank()) {
                                    onAddCustomBlockedDomain(newBlockedDomain)
                                    newBlockedDomain = ""
                                }
                            },
                            shape = RoundedCornerShape(14.dp)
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
            AmoledSection(title = strings.excludedDomainsTitle) {
                Text(strings.excludedDomainsDesc, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(10.dp))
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newExcludedDomain.isNotBlank()) {
                                onAddExcludedDomain(newExcludedDomain)
                                newExcludedDomain = ""
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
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
            AmoledSection(title = strings.dnsSectionTitle) {
                SettingSwitchRow(
                    title = strings.dohToggleTitle,
                    subtitle = strings.dohToggleDesc,
                    checked = settings.dohEnabled,
                    onCheckedChange = onDohToggle
                )
                if (settings.dohEnabled) {
                    HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(vertical = 8.dp))
                    SettingSwitchRow(
                        title = strings.hijackDnsTitle,
                        subtitle = strings.hijackDnsDesc,
                        checked = settings.hijackAllDns,
                        onCheckedChange = onHijackDnsToggle
                    )
                }
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(vertical = 10.dp))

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
                        shape = RoundedCornerShape(12.dp)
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
                            .clip(RoundedCornerShape(12.dp))
                            .applePressFeedback(pressedScale = 0.985f, hapticOnPress = true, onClick = { onSelectDnsProvider(provider.id) })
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
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold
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
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onCustomDohUrlSave(customDohDraft) },
                                shape = RoundedCornerShape(14.dp)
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
            AmoledSection(title = strings.splitSectionTitle) {
                val modes = listOf(
                    Triple(SplitTunnelMode.ALL_APPS, strings.allAppsTitle, strings.allAppsDesc),
                    Triple(SplitTunnelMode.EXCLUDE_SELECTED, strings.excludeAppsTitle, strings.excludeAppsDesc),
                    Triple(SplitTunnelMode.INCLUDE_SELECTED, strings.includeAppsTitle, strings.includeAppsDesc)
                )
                modes.forEach { (mode, title, desc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .applePressFeedback(pressedScale = 0.985f, hapticOnPress = true, onClick = { onSplitModeChange(mode) })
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
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchAppsPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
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
                        .applePressFeedback(pressedScale = 0.985f, hapticOnPress = true, onClick = { onTogglePackage(app.packageName) }),
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                    border = BorderStroke(0.75.dp, if (checked) palette.emeraldPrimary else palette.hairline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { onTogglePackage(app.packageName) })
                        Spacer(modifier = Modifier.width(6.dp))
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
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
            AmoledSection(title = strings.configShareTitle) {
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
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.exportBtn)
                    }
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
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
            AmoledSection(title = strings.generalSectionTitle) {
                SettingSwitchRow(
                    title = strings.ipv6Title,
                    subtitle = strings.ipv6Desc,
                    checked = settings.ipv6Enabled,
                    onCheckedChange = onIpv6Toggle
                )
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(vertical = 8.dp))
                SettingSwitchRow(
                    title = strings.bootStartTitle,
                    subtitle = strings.bootStartDesc,
                    checked = settings.autoStartOnBoot,
                    onCheckedChange = onAutoStartToggle
                )
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(vertical = 10.dp))
                OutlinedButton(
                    onClick = onReopenOnboarding,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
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
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            }
        )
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
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 108.dp)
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
            border = BorderStroke(0.75.dp, palette.hairline),
            shape = RoundedCornerShape(22.dp)
        ) {
            if (logs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(strings.logsEmpty, color = Color(0xFF8E8E93), style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(logs.asReversed()) { entry ->
                        val levelColor = when (entry.level) {
                            "ERROR" -> Color(0xFFFF453A)
                            "WARN" -> Color(0xFFFF9F0A)
                            else -> Color(0xFF30D158)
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
