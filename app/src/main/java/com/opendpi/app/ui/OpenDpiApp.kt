package com.opendpi.app.ui

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opendpi.app.data.QrCodeHelper
import com.opendpi.app.model.AccentSkin
import com.opendpi.app.model.AppLanguage
import com.opendpi.app.model.AppSettings
import com.opendpi.app.model.BeforeAfterTargetResult
import com.opendpi.app.model.ConnectionStatus
import com.opendpi.app.model.DiagnosticTargetResult
import com.opendpi.app.model.DnsBenchmarkResult
import com.opendpi.app.model.DnsProviders
import com.opendpi.app.model.DnsQueryLog
import com.opendpi.app.model.DnsQueryOutcome
import com.opendpi.app.model.DpiProfiles
import com.opendpi.app.model.JitterDiagnosticsResult
import com.opendpi.app.model.LogEntry
import com.opendpi.app.model.NetworkKind
import com.opendpi.app.model.ProfileTestResult
import com.opendpi.app.model.SplitTunnelMode
import com.opendpi.app.model.ThemeMode
import com.opendpi.app.ui.components.AmoledSection
import com.opendpi.app.ui.components.AmoledSparkline
import com.opendpi.app.ui.components.ConnectingOrbSweep
import com.opendpi.app.ui.components.MotionTokens
import com.opendpi.app.ui.components.applePressFeedback
import com.opendpi.app.ui.theme.LocalOpenDpiPalette
import com.opendpi.app.ui.theme.skinPreviewColor
import com.opendpi.app.vpn.VpnRuntimeState
import com.opendpi.app.widget.OpenDpiWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private data class NavTab(val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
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
    val dnsQueries by viewModel.dnsQueries.collectAsState()
    val pingHistory by viewModel.pingHistory.collectAsState()
    val rxHistory by viewModel.rxHistory.collectAsState()
    val usageAccessGranted by viewModel.usageAccessGranted.collectAsState()
    val locationPermissionGranted by viewModel.locationPermissionGranted.collectAsState()
    val currentWifiSsid by viewModel.currentWifiSsid.collectAsState()
    val testResults by viewModel.testResults.collectAsState()
    val isTesting by viewModel.isTestingProfiles.collectAsState()
    val diagnosticResults by viewModel.diagnosticResults.collectAsState()
    val isRunningDiagnostics by viewModel.isRunningDiagnostics.collectAsState()
    val beforeAfterResults by viewModel.beforeAfterResults.collectAsState()
    val isRunningComparison by viewModel.isRunningComparison.collectAsState()
    val jitterResult by viewModel.jitterResult.collectAsState()
    val isRunningJitter by viewModel.isRunningJitter.collectAsState()
    val localLanIp by viewModel.localLanIp.collectAsState()
    val dnsBenchmarks by viewModel.dnsBenchmarks.collectAsState()
    val isBenchmarkingDns by viewModel.isBenchmarkingDns.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val appsLoading by viewModel.appsLoading.collectAsState()
    val batteryExempt by viewModel.batteryExempt.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()

    val palette = LocalOpenDpiPalette.current

    if (!settingsLoaded) {
        Box(modifier = Modifier.fillMaxSize().background(palette.bgCanvas))
        return
    }

    if (!settings.onboardingCompleted) {
        OnboardingScreen(
            settings = settings,
            batteryExempt = batteryExempt,
            testResults = testResults,
            isTestingProfiles = isTesting,
            onLanguageChange = viewModel::setAppLanguage,
            onSkinChange = viewModel::setAccentSkin,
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
    val isTr = settings.appLanguage == AppLanguage.TR
    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val tabs = remember(strings) {
        listOf(
            NavTab(strings.tabHome, Icons.Rounded.Shield),
            NavTab(strings.tabProfiles, Icons.Rounded.Tune),
            NavTab(strings.tabSettings, Icons.Rounded.Settings),
            NavTab(strings.tabLogs, Icons.Rounded.Terminal)
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })

    // System Back button navigates back to Home (Connect) tab before exiting the app
    BackHandler(enabled = pagerState.currentPage != 0) {
        uiScope.launch { pagerState.animateScrollToPage(0) }
    }

    // Quick-action bottom sheets reachable with one thumb from Home
    var showProfileSheet by remember { mutableStateOf(false) }
    var showDnsSheet by remember { mutableStateOf(false) }

    if (showProfileSheet) {
        QuickProfileBottomSheet(
            isTr = isTr,
            selectedProfileId = settings.selectedProfileId,
            onSelect = { id ->
                viewModel.selectProfile(id)
                showProfileSheet = false
            },
            onOpenAllProfiles = {
                showProfileSheet = false
                uiScope.launch { pagerState.animateScrollToPage(1) }
            },
            onDismiss = { showProfileSheet = false }
        )
    }

    if (showDnsSheet) {
        QuickDnsBottomSheet(
            isTr = isTr,
            strings = strings,
            settings = settings,
            dnsBenchmarks = dnsBenchmarks,
            isBenchmarkingDns = isBenchmarkingDns,
            onDohToggle = viewModel::setDohEnabled,
            onSelectProvider = { id ->
                viewModel.selectDnsProvider(id)
                showDnsSheet = false
            },
            onRunDnsBenchmark = viewModel::runDnsBenchmark,
            onDismiss = { showDnsSheet = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
            .statusBarsPadding()
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                0 -> ConnectScreen(
                    strings = strings,
                    isTr = isTr,
                    vpnState = vpnState,
                    settings = settings,
                    pingHistory = pingHistory,
                    rxHistory = rxHistory,
                    isTesting = isTesting,
                    diagnosticResults = diagnosticResults,
                    isRunningDiagnostics = isRunningDiagnostics,
                    beforeAfterResults = beforeAfterResults,
                    isRunningComparison = isRunningComparison,
                    jitterResult = jitterResult,
                    isRunningJitter = isRunningJitter,
                    onToggleVpn = onToggleVpn,
                    onRefreshConnection = viewModel::refreshConnection,
                    onQuickPickProfile = { showProfileSheet = true },
                    onQuickPickDns = { showDnsSheet = true },
                    onApplyScenario = viewModel::applyQuickScenario,
                    onStartAutoTest = {
                        uiScope.launch { pagerState.animateScrollToPage(1) }
                        viewModel.runProfileAutoTest()
                    },
                    onRunLiveAccessTest = viewModel::runLiveAccessTest,
                    onRunBeforeAfter = viewModel::runBeforeAfterComparison,
                    onRunJitterTest = viewModel::runJitterTest,
                    onAutoAdaptToggle = viewModel::setAutoAdaptNetwork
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
                    usageAccessGranted = usageAccessGranted,
                    locationPermissionGranted = locationPermissionGranted,
                    currentWifiSsid = currentWifiSsid,
                    onRefreshBattery = viewModel::refreshBatteryExemption,
                    onRefreshUsageAccess = viewModel::refreshUsageAccess,
                    onRefreshWifiState = viewModel::refreshWifiState,
                    onLoadApps = viewModel::loadInstalledAppsIfNeeded,
                    onThemeChange = viewModel::setThemeMode,
                    onSkinChange = viewModel::setAccentSkin,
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
                    onAppTriggerToggle = viewModel::setAppTriggerEnabled,
                    onAppTriggerAutoStopToggle = viewModel::setAppTriggerAutoStop,
                    onToggleTriggerPackage = viewModel::toggleAppTriggerPackage,
                    onSelectPopularTriggerApps = viewModel::selectPopularTriggerApps,
                    onClearTriggerApps = viewModel::clearTriggerApps,
                    onTrustedWifiToggle = viewModel::setTrustedWifiEnabled,
                    onAddTrustedWifi = viewModel::addTrustedWifiSsid,
                    onRemoveTrustedWifi = viewModel::removeTrustedWifiSsid,
                    onAddCurrentWifi = viewModel::addCurrentWifiToTrusted,
                    localLanIp = localLanIp,
                    onLanShareToggle = viewModel::setLanShareEnabled,
                    onAutoAdaptToggle = viewModel::setAutoAdaptNetwork,
                    onIpv6Toggle = viewModel::setIpv6Enabled,
                    onAutoStartToggle = viewModel::setAutoStartOnBoot,
                    onReopenOnboarding = { viewModel.setOnboardingCompleted(false) },
                    onShowBanner = { msg -> uiScope.launch { snackbarHostState.showSnackbar(msg) } },
                    onExportConfig = {
                        val json = viewModel.exportConfigJson()
                        uiScope.launch {
                            snackbarHostState.showSnackbar(
                                if (isTr) "JSON panoya kopyalandı." else "JSON copied to clipboard."
                            )
                        }
                        json
                    },
                    onExportCompactConfig = viewModel::exportCompactConfigJson,
                    onImportConfig = viewModel::importConfigJson
                )
                else -> LogsScreen(
                    strings = strings,
                    isTr = isTr,
                    logs = logs,
                    dnsQueries = dnsQueries,
                    excludedDomains = settings.excludedDomains,
                    blockedDomains = settings.customBlockedDomains,
                    onClear = viewModel::clearLogs,
                    onClearDns = viewModel::clearDnsQueries,
                    onBlockDnsDomain = { domain ->
                        if (!settings.adBlockEnabled) viewModel.setAdBlockEnabled(true)
                        viewModel.addCustomBlockedDomain(domain)
                    },
                    onBypassDnsDomain = viewModel::addExcludedDomain,
                    onCopied = {
                        uiScope.launch {
                            snackbarHostState.showSnackbar(
                                if (isTr) "Log panoya kopyalandı." else "Logs copied to clipboard."
                            )
                        }
                    }
                )
            }
        }

        // Scroll-edge fade mask instead of a hard bottom bar divider
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(100.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.bgCanvas.copy(alpha = 0.88f),
                            palette.bgCanvas
                        )
                    )
                )
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 84.dp, start = 16.dp, end = 16.dp)
        )

        FloatingAppleTabBar(
            tabs = tabs,
            selectedIndex = pagerState.currentPage,
            onSelect = { idx ->
                uiScope.launch { pagerState.animateScrollToPage(idx) }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickProfileBottomSheet(
    isTr: Boolean,
    selectedProfileId: String,
    onSelect: (String) -> Unit,
    onOpenAllProfiles: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (palette.isDark) Color(0xFF0A0A0C) else palette.bgSurface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isTr) "Hızlı Profil Seçimi" else "Quick Profile Switch",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                TextButton(onClick = onOpenAllProfiles) {
                    Text(if (isTr) "Test / Detay" else "Test / More", color = palette.accentText)
                }
            }

            DpiProfiles.presets.forEachIndexed { idx, profile ->
                val chosen = profile.id == selectedProfileId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .applePressFeedback(
                            pressedScale = 0.985f,
                            hapticOnPress = true,
                            onClick = { onSelect(profile.id) }
                        ),
                    shape = RoundedCornerShape(14.dp),
                    color = if (chosen) palette.accentContainer else Color.Transparent,
                    border = BorderStroke(
                        0.75.dp,
                        if (chosen) palette.accentSolid.copy(alpha = 0.5f) else palette.borderHairline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = profile.subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (chosen) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.accentText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                if (idx < DpiProfiles.presets.lastIndex) {
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickDnsBottomSheet(
    isTr: Boolean,
    strings: AppStrings,
    settings: AppSettings,
    dnsBenchmarks: List<DnsBenchmarkResult>,
    isBenchmarkingDns: Boolean,
    onDohToggle: (Boolean) -> Unit,
    onSelectProvider: (String) -> Unit,
    onRunDnsBenchmark: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val latencyByProvider = remember(dnsBenchmarks) { dnsBenchmarks.associateBy { it.providerId } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (palette.isDark) Color(0xFF0A0A0C) else palette.bgSurface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.dnsSectionTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                OutlinedButton(
                    onClick = onRunDnsBenchmark,
                    enabled = !isBenchmarkingDns,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (isBenchmarkingDns) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = palette.accentSolid)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.measuringText, fontSize = 12.sp)
                    } else {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(14.dp), tint = palette.accentText)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isTr) "Hız Ölç" else "Benchmark", fontSize = 12.sp)
                    }
                }
            }

            SettingSwitchRow(
                title = strings.dohToggleTitle,
                subtitle = strings.dohToggleDesc,
                checked = settings.dohEnabled,
                onCheckedChange = onDohToggle
            )

            HorizontalDivider(color = palette.borderHairline)

            DnsProviders.all.forEach { provider ->
                val chosen = settings.dnsProviderId == provider.id
                val bench = latencyByProvider[provider.id]
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .applePressFeedback(
                            pressedScale = 0.985f,
                            hapticOnPress = true,
                            onClick = { onSelectProvider(provider.id) }
                        ),
                    shape = RoundedCornerShape(14.dp),
                    color = if (chosen) palette.accentContainer else Color.Transparent,
                    border = BorderStroke(
                        0.75.dp,
                        if (chosen) palette.accentSolid.copy(alpha = 0.5f) else palette.borderHairline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(provider.name, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(provider.subtitle, color = palette.textSecondary, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (bench != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (bench.reachable) "${bench.latencyMs} ms" else "Err",
                                color = if (bench.reachable) palette.statusSuccess else palette.statusError,
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (chosen) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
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
        shape = RoundedCornerShape(28.dp),
        color = palette.chromeSurface,
        border = if (palette.isDark) BorderStroke(0.75.dp, palette.borderHairline) else null,
        shadowElevation = if (palette.isDark) 0.dp else 6.dp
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
                    targetValue = if (isSelected) palette.accentContainer else Color.Transparent,
                    animationSpec = MotionTokens.stateTween(),
                    label = "tabPillColor"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) palette.accentText else palette.textSecondary,
                    animationSpec = MotionTokens.stateTween(),
                    label = "tabContentColor"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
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
                        modifier = Modifier.size(20.dp)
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
    isTr: Boolean,
    vpnState: VpnRuntimeState,
    settings: AppSettings,
    pingHistory: List<Long>,
    rxHistory: List<Long>,
    isTesting: Boolean,
    diagnosticResults: List<DiagnosticTargetResult>,
    isRunningDiagnostics: Boolean,
    beforeAfterResults: List<BeforeAfterTargetResult>,
    isRunningComparison: Boolean,
    jitterResult: JitterDiagnosticsResult?,
    isRunningJitter: Boolean,
    onToggleVpn: () -> Unit,
    onRefreshConnection: () -> Unit,
    onQuickPickProfile: () -> Unit,
    onQuickPickDns: () -> Unit,
    onApplyScenario: (QuickScenarioMode) -> Unit,
    onStartAutoTest: () -> Unit,
    onRunLiveAccessTest: (String) -> Unit,
    onRunBeforeAfter: () -> Unit,
    onRunJitterTest: () -> Unit,
    onAutoAdaptToggle: (Boolean) -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    val haptic = LocalHapticFeedback.current
    val isConnected = vpnState.status == ConnectionStatus.CONNECTED
    val isBusy = vpnState.status == ConnectionStatus.CONNECTING ||
        vpnState.status == ConnectionStatus.STOPPING

    var customSite by remember { mutableStateOf("") }
    var diagMode by remember { mutableStateOf(0) } // 0 = live, 1 = before/after, 2 = jitter/loss
    var diagnosticsExpanded by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(diagnosticResults.isNotEmpty(), beforeAfterResults.isNotEmpty(), jitterResult != null) {
        if (diagnosticResults.isNotEmpty() || beforeAfterResults.isNotEmpty() || jitterResult != null) {
            diagnosticsExpanded = true
        }
    }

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
    val effectiveArgs = if (activeProfile.isCustom) settings.customProfileArgs else activeProfile.args
    val directUdpActive = isConnected && !DpiProfiles.tokenizeArgs(effectiveArgs).any { it == "-a" || it == "--udp-fake" }
    val activeDns = DnsProviders.findById(settings.dnsProviderId)

    val ringColor by animateColorAsState(
        targetValue = when (vpnState.status) {
            ConnectionStatus.CONNECTED -> palette.accentSolid
            ConnectionStatus.CONNECTING, ConnectionStatus.STOPPING -> palette.statusWarning
            ConnectionStatus.ERROR -> palette.statusError
            ConnectionStatus.DISCONNECTED -> palette.borderStrong
        },
        animationSpec = MotionTokens.stateTween(),
        label = "orbRingColor"
    )

    val orbSurfaceColor by animateColorAsState(
        targetValue = if (isConnected) palette.accentContainer else palette.bgSurface,
        animationSpec = MotionTokens.stateTween(),
        label = "orbSurfaceColor"
    )

    val auraAlpha by animateFloatAsState(
        targetValue = if (isConnected) 0.28f else 0f,
        animationSpec = MotionTokens.transitionTween(),
        label = "orbAuraAlpha"
    )

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = navBottom + 136.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isConnected) {
                        Surface(
                            modifier = Modifier
                                .size(30.dp)
                                .applePressFeedback(
                                    pressedScale = 0.90f,
                                    hapticOnPress = true,
                                    onClick = onRefreshConnection
                                ),
                            shape = CircleShape,
                            color = palette.bgSurface,
                            border = BorderStroke(0.75.dp, palette.borderHairline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = if (isTr) "Bağlantıyı Tazele" else "Refresh Connection",
                                    tint = palette.accentText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        NetworkBadge(kind = vpnState.networkKind)
                    }
                    StatusChip(status = vpnState.status, strings = strings)
                }
            }
        }

        // Single Authored Hero Piece: Precision AMOLED Power Orb
        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(200.dp)
            ) {
                if (auraAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .graphicsLayer { alpha = auraAlpha }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        palette.accentSolid,
                                        palette.accentSolid.copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                if (isBusy) {
                    ConnectingOrbSweep(
                        size = 176.dp,
                        accentColor = ringColor
                    )
                }

                Surface(
                    modifier = Modifier
                        .size(160.dp)
                        .applePressFeedback(
                            pressedScale = 0.93f,
                            enabled = !isTesting,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleVpn()
                            }
                        ),
                    shape = CircleShape,
                    color = orbSurfaceColor,
                    border = BorderStroke(if (isConnected) 2.25.dp else 1.dp, ringColor),
                    shadowElevation = 0.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = if (isConnected) strings.btnStop else strings.btnStart,
                            tint = when {
                                isConnected -> palette.accentText
                                isBusy -> palette.statusWarning
                                else -> palette.textPrimary
                            },
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (vpnState.status) {
                                ConnectionStatus.CONNECTED -> strings.btnStop
                                ConnectionStatus.CONNECTING -> strings.btnConnecting
                                ConnectionStatus.STOPPING -> strings.btnStopping
                                else -> strings.btnStart
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            color = if (isConnected) palette.accentText else palette.textSecondary
                        )
                    }
                }
            }
        }

        // Compact Status + Direct UDP Badge + Tabular Duration
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isConnected) {
                        Text(
                            text = formatDuration(elapsedSeconds),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = palette.accentText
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
                }

                if (isConnected) {
                    val livePing = vpnState.livePingMs
                    val pingColor = when {
                        livePing == null -> palette.accentText
                        livePing <= 60L -> palette.statusSuccess
                        livePing <= 150L -> palette.statusWarning
                        else -> palette.statusError
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.applePressFeedback(
                                pressedScale = 0.95f,
                                hapticOnPress = true,
                                onClick = onRefreshConnection
                            ),
                            color = palette.accentContainer,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.75.dp, pingColor.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = pingColor, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                val badgeText = buildString {
                                    if (livePing != null) {
                                        append("$livePing ms")
                                        if (directUdpActive) append(" • Direct UDP")
                                    } else if (directUdpActive) {
                                        append("Direct UDP • 0-Hop")
                                    } else {
                                        append(if (isTr) "Ölçülüyor..." else "Probing...")
                                    }
                                }
                                Text(
                                    text = badgeText,
                                    color = pingColor,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (settings.adBlockEnabled && settings.dohEnabled) {
                            Surface(
                                color = palette.bgSurface,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.75.dp, palette.borderHairline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Block, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${vpnState.blockedAdsCount} ${if (isTr) "reklam" else "ads"}",
                                        color = palette.textPrimary,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = strings.zeroServerNote,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                }
            }
        }

        if (vpnState.errorMessage != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.statusError.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, palette.statusError.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = palette.statusError)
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

        // Live Traffic Telemetry + In-App AMOLED Ping & Speed Sparkline
        item {
            var showPingGraph by remember { mutableStateOf(true) }
            AmoledSection {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrafficColumn(
                        icon = Icons.Rounded.ArrowDownward,
                        tint = palette.accentText,
                        label = strings.download,
                        speedText = "${formatBytes(vpnState.stats.rxBytesPerSec)}/s",
                        totalText = "${strings.total} ${formatBytes(vpnState.stats.rxBytes)}"
                    )
                    Box(
                        modifier = Modifier
                            .width(0.75.dp)
                            .height(42.dp)
                            .background(palette.borderHairline)
                    )
                    TrafficColumn(
                        icon = Icons.Rounded.ArrowUpward,
                        tint = palette.statusInfo,
                        label = strings.upload,
                        speedText = "${formatBytes(vpnState.stats.txBytesPerSec)}/s",
                        totalText = "${strings.total} ${formatBytes(vpnState.stats.txBytes)}"
                    )
                }

                val activeSeries = if (showPingGraph && pingHistory.size >= 2) pingHistory else rxHistory
                if (isConnected && activeSeries.size >= 2) {
                    HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .applePressFeedback(
                                pressedScale = 0.985f,
                                hapticOnPress = true,
                                onClick = { showPingGraph = !showPingGraph }
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isPingMode = showPingGraph && pingHistory.size >= 2
                        Text(
                            text = if (isPingMode) {
                                if (isTr) "Canlı Ping Grafiği" else "Live Ping Graph"
                            } else {
                                if (isTr) "Canlı İndirme Hızı" else "Live Throughput"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        val minV = activeSeries.minOrNull() ?: 0L
                        val maxV = activeSeries.maxOrNull() ?: 0L
                        Text(
                            text = if (isPingMode) "$minV–$maxV ms" else "${formatBytes(maxV)}/s pik",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isPingMode) palette.accentText else palette.statusInfo,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    AmoledSparkline(
                        values = activeSeries,
                        lineColor = if (showPingGraph && pingHistory.size >= 2) palette.accentSolid else palette.statusInfo
                    )
                }
            }
        }

        // Ergonomic One-Thumb Control Hub: Direct Bottom-Sheet Switchers for Profile & DNS + Quick Toggles
        item {
            AmoledSection {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .applePressFeedback(
                            pressedScale = 0.985f,
                            hapticOnPress = true,
                            onClick = onQuickPickProfile
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accentContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(19.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.separateMobileProfile) strings.activeProfileAutoLabel else strings.activeProfileLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Text(
                            text = activeProfile.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = strings.change, tint = palette.textTertiary)
                }

                HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .applePressFeedback(
                            pressedScale = 0.985f,
                            hapticOnPress = true,
                            onClick = onQuickPickDns
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accentContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Dns, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.dnsProtection, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                        Text(
                            text = if (settings.dohEnabled) {
                                if (activeDns.isCustom) "DoH • ${settings.customDohUrl.ifBlank { "1.1.1.1" }}"
                                else "${activeDns.name.substringBefore(" •")} • DoH"
                            } else {
                                "${activeDns.fallbackPlainIp} (Standart UDP)"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = strings.change, tint = palette.textTertiary)
                }

                HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 10.dp))

                // 1-Tap Quick Scenario Modes (zero background overhead)
                val activeScenario = when {
                    settings.selectedProfileId == DpiProfiles.ID_GAMING_LOW_PING && !settings.adBlockEnabled -> QuickScenarioMode.GAMING
                    settings.adBlockEnabled && settings.dohEnabled -> QuickScenarioMode.PRIVACY
                    settings.selectedProfileId == DpiProfiles.ID_SMART_AUTO && !settings.adBlockEnabled -> QuickScenarioMode.STANDARD
                    else -> null
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgControl)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppleSegmentButton(
                        label = if (isTr) "Standart" else "Standard",
                        selected = activeScenario == QuickScenarioMode.STANDARD,
                        onClick = { onApplyScenario(QuickScenarioMode.STANDARD) },
                        modifier = Modifier.weight(1f)
                    )
                    AppleSegmentButton(
                        label = if (isTr) "Oyun" else "Gaming",
                        selected = activeScenario == QuickScenarioMode.GAMING,
                        onClick = { onApplyScenario(QuickScenarioMode.GAMING) },
                        modifier = Modifier.weight(1f)
                    )
                    AppleSegmentButton(
                        label = if (isTr) "Reklamsız" else "Ad-Free",
                        selected = activeScenario == QuickScenarioMode.PRIVACY,
                        onClick = { onApplyScenario(QuickScenarioMode.PRIVACY) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Collapsible Diagnostics Card (keeps Home clean and thumb-reachable!)
        item {
            val chevronAngle by animateFloatAsState(
                targetValue = if (diagnosticsExpanded) 180f else 0f,
                animationSpec = MotionTokens.stateTween(),
                label = "diagChevron"
            )
            AmoledSection {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .applePressFeedback(
                            pressedScale = 0.985f,
                            hapticOnPress = true,
                            onClick = { diagnosticsExpanded = !diagnosticsExpanded }
                        )
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(strings.diagnosticsTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                text = if (isTr) "Discord, Roblox, YouTube anlık ping ölç" else "Measure live Discord & Roblox ping",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.graphicsLayer { rotationZ = chevronAngle }
                    )
                }

                AnimatedVisibility(
                    visible = diagnosticsExpanded,
                    enter = fadeIn(MotionTokens.stateTween()) + expandVertically(MotionTokens.transitionTween()),
                    exit = fadeOut(MotionTokens.stateTween()) + shrinkVertically(MotionTokens.transitionTween())
                ) {
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.bgControl)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AppleSegmentButton(
                                label = strings.diagnosticsLiveMode,
                                selected = diagMode == 0,
                                onClick = { diagMode = 0 },
                                modifier = Modifier.weight(1f)
                            )
                            AppleSegmentButton(
                                label = strings.diagnosticsCompareMode,
                                selected = diagMode == 1,
                                onClick = { diagMode = 1 },
                                modifier = Modifier.weight(1f)
                            )
                            AppleSegmentButton(
                                label = if (isTr) "Jitter / Kayıp" else "Jitter / Loss",
                                selected = diagMode == 2,
                                onClick = { diagMode = 2 },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (diagMode == 0) {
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
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { onRunLiveAccessTest(customSite) },
                                    enabled = !isRunningDiagnostics,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accentSolid,
                                        contentColor = palette.accentOnSolid
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 15.dp),
                                    modifier = Modifier.applePressFeedback(pressedScale = 0.96f)
                                ) {
                                    if (isRunningDiagnostics) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accentOnSolid)
                                    } else {
                                        Text(strings.testNow, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (diagnosticResults.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                diagnosticResults.forEachIndexed { idx, res ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            when {
                                                res.isTesting -> CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = palette.accentSolid
                                                )
                                                res.reachable -> Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = palette.statusSuccess,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                else -> Icon(
                                                    Icons.Rounded.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = palette.statusError,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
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
                                                res.reachable -> palette.statusSuccess
                                                else -> palette.statusError
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (idx < diagnosticResults.lastIndex) {
                                        HorizontalDivider(color = palette.borderHairline)
                                    }
                                }
                            }
                        } else if (diagMode == 1) {
                            Button(
                                onClick = onRunBeforeAfter,
                                enabled = !isRunningComparison,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accentSolid,
                                    contentColor = palette.accentOnSolid
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .applePressFeedback(pressedScale = 0.97f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isRunningComparison) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accentOnSolid)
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
                                        .padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(if (isTr) "Hedef" else "Target", color = palette.textTertiary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.2f))
                                    Text(strings.directHeader.uppercase(), color = palette.textTertiary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                    Text(strings.openDpiHeader.uppercase(), color = palette.accentText, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                }
                                HorizontalDivider(color = palette.borderHairline)
                                beforeAfterResults.forEachIndexed { idx, res ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(res.name, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1.2f))
                                        Text(
                                            text = when {
                                                res.isTesting -> "..."
                                                res.directReachable -> "${res.directLatencyMs} ms"
                                                else -> strings.blockedText
                                            },
                                            color = if (res.directReachable) palette.textSecondary else palette.statusError,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = when {
                                                res.isTesting -> "..."
                                                res.bypassReachable -> "${res.bypassLatencyMs} ms"
                                                else -> strings.blockedText
                                            },
                                            color = if (res.bypassReachable) palette.statusSuccess else palette.statusError,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (idx < beforeAfterResults.lastIndex) {
                                        HorizontalDivider(color = palette.borderHairline)
                                    }
                                }
                            }
                        } else {
                            Button(
                                onClick = onRunJitterTest,
                                enabled = !isRunningJitter,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accentSolid,
                                    contentColor = palette.accentOnSolid
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .applePressFeedback(pressedScale = 0.97f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isRunningJitter) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accentOnSolid)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.measuringText, fontWeight = FontWeight.Bold)
                                } else {
                                    Text(
                                        if (isTr) "Jitter & Paket Kaybı Ölç (İSS vs OpenDPI)" else "Measure Jitter & Loss (ISP vs OpenDPI)",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (jitterResult != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = palette.accentContainer,
                                    border = BorderStroke(0.75.dp, palette.accentSolid.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = jitterResult.verdict,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(if (isTr) "Direkt İSS (1.1.1.1)" else "Direct ISP (1.1.1.1)", color = palette.textPrimary, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${jitterResult.directIsp.avgMs} ms • ±${jitterResult.directIsp.jitterMs} ms • %${jitterResult.directIsp.lossPercent}",
                                        color = palette.textSecondary,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (jitterResult.openDpiDiscord != null) {
                                    HorizontalDivider(color = palette.borderHairline)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("OpenDPI (Discord)", color = palette.textPrimary, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "${jitterResult.openDpiDiscord.avgMs} ms • ±${jitterResult.openDpiDiscord.jitterMs} ms • %${jitterResult.openDpiDiscord.lossPercent}",
                                            color = palette.statusSuccess,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        SettingSwitchRow(
                            title = if (isTr) "Ağ Değişince Oto Yenile (Wi-Fi / Mobil)" else "Auto-Refresh on Network Switch",
                            subtitle = if (isTr) "Wi-Fi ↔ Mobil/Hotspot geçişinde soketleri tazeler, gerekirse profili uyarlar" else "Refreshes sockets & adapts profile on Wi-Fi/Mobile switch",
                            checked = settings.autoAdaptNetwork,
                            onCheckedChange = onAutoAdaptToggle
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onStartAutoTest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .applePressFeedback(pressedScale = 0.97f, hapticOnPress = true),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.75.dp, palette.borderStrong)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.findBestProfileBtn,
                                color = palette.textPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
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
        targetValue = if (selected) palette.bgSurface else Color.Transparent,
        animationSpec = MotionTokens.stateTween(),
        label = "segBg"
    )
    Surface(
        modifier = modifier
            .applePressFeedback(pressedScale = 0.96f, hapticOnPress = true, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = if (selected) BorderStroke(0.75.dp, palette.borderStrong) else null
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) palette.textPrimary else palette.textSecondary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NetworkBadge(kind: NetworkKind) {
    val palette = LocalOpenDpiPalette.current
    val icon = if (kind == NetworkKind.WIFI) Icons.Rounded.Wifi else Icons.Rounded.CellTower
    Surface(
        color = palette.bgSurface,
        shape = RoundedCornerShape(50),
        border = BorderStroke(0.75.dp, palette.borderHairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(kind.label, color = palette.textPrimary, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun StatusChip(status: ConnectionStatus, strings: AppStrings) {
    val palette = LocalOpenDpiPalette.current
    val (bg, fg, label) = when (status) {
        ConnectionStatus.CONNECTED -> Triple(palette.accentContainer, palette.accentText, strings.statusActive)
        ConnectionStatus.CONNECTING -> Triple(palette.statusWarning.copy(alpha = 0.16f), palette.statusWarning, strings.statusConnecting)
        ConnectionStatus.STOPPING -> Triple(palette.statusWarning.copy(alpha = 0.16f), palette.statusWarning, strings.statusStopping)
        ConnectionStatus.ERROR -> Triple(palette.statusError.copy(alpha = 0.16f), palette.statusError, strings.statusError)
        ConnectionStatus.DISCONNECTED -> Triple(palette.bgSurface, palette.textSecondary, strings.statusOff)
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = speedText,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = palette.textPrimary
        )
        Text(
            text = totalText,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = palette.textTertiary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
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

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = navBottom + 136.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(strings.profilesTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                Text(strings.profilesDesc, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            }
        }

        // Auto-tester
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentSolid,
                        contentColor = palette.accentOnSolid
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = palette.accentOnSolid, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.testingProfiles, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.runAutoTestNow, fontWeight = FontWeight.Bold)
                    }
                }

                if (testResults.isNotEmpty()) {
                    HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 12.dp))
                    testResults.forEachIndexed { idx, res ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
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
                                    color = if (res.passedCount == res.totalCount) palette.statusSuccess else palette.textSecondary,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                                )
                            }
                            if (res.isTesting) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accentSolid)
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
                        if (idx < testResults.lastIndex) {
                            HorizontalDivider(color = palette.borderHairline)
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.bgControl)
                            .padding(3.dp),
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

        // Curated 5-profile list (no redundant bloat)
        item {
            AmoledSection(title = "DPI") {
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) palette.accentContainer.copy(alpha = 0.65f) else Color.Transparent)
                            .applePressFeedback(
                                pressedScale = 0.985f,
                                hapticOnPress = true,
                                onClick = onPick
                            )
                            .padding(horizontal = 6.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selected, onClick = onPick)
                            Spacer(modifier = Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(profile.subtitle, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(20.dp))
                            }
                        }

                        if (profile.isCustom && selected) {
                            val isTr = settings.appLanguage == AppLanguage.TR
                            val parsedTokens = remember(customDraft) { DpiProfiles.tokenizeArgs(customDraft) }
                            val usesUdpFake = remember(parsedTokens) {
                                parsedTokens.any { it == "-a" || it == "--udp-fake" }
                            }
                            val quickFlags = remember(isTr) {
                                listOf(
                                    "+ SNI" to "-s 1+s",
                                    "+ OOB" to "-o 1",
                                    "+ TLS Rec" to "-r 1+s",
                                    "+ Disorder" to "-d 1",
                                    "+ Fake TTL" to "-f -1 -t 5",
                                    "+ Host" to "-M h,d,r",
                                    (if (isTr) "+ Yedek" else "+ Auto") to "-A t,r,s"
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = customDraft,
                                onValueChange = { customDraft = it },
                                label = { Text("ciadpi") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
                                singleLine = false,
                                maxLines = 4
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                quickFlags.forEach { (label, flag) ->
                                    FilterChip(
                                        selected = customDraft.contains(flag),
                                        onClick = {
                                            customDraft = if (customDraft.isBlank()) flag
                                            else "${customDraft.trim()} $flag"
                                        },
                                        label = { Text(label, fontSize = 11.5.sp) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (usesUdpFake) {
                                        if (isTr) "Direct UDP: Kapalı (-a)" else "Direct UDP: Off (-a)"
                                    } else {
                                        if (isTr) "Direct UDP: Aktif (Oyun hızlı)" else "Direct UDP: Active"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (usesUdpFake) palette.statusWarning else palette.statusSuccess
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = { customDraft = "-s 1+s -o 1" },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (isTr) "Sıfırla" else "Reset", fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onUpdateCustomArgs(customDraft.trim()) },
                                        enabled = customDraft.trim().isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(strings.saveParams)
                                    }
                                }
                            }
                        }
                    }
                    if (index < DpiProfiles.presets.lastIndex) {
                        HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    usageAccessGranted: Boolean,
    locationPermissionGranted: Boolean,
    currentWifiSsid: String?,
    onRefreshBattery: () -> Unit,
    onRefreshUsageAccess: () -> Unit,
    onRefreshWifiState: () -> Unit,
    onLoadApps: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSkinChange: (AccentSkin) -> Unit,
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
    onAppTriggerToggle: (Boolean) -> Unit,
    onAppTriggerAutoStopToggle: (Boolean) -> Unit,
    onToggleTriggerPackage: (String) -> Unit,
    onSelectPopularTriggerApps: () -> Unit,
    onClearTriggerApps: () -> Unit,
    onTrustedWifiToggle: (Boolean) -> Unit,
    onAddTrustedWifi: (String) -> Unit,
    onRemoveTrustedWifi: (String) -> Unit,
    onAddCurrentWifi: () -> Unit,
    localLanIp: String?,
    onLanShareToggle: (Boolean) -> Unit,
    onAutoAdaptToggle: (Boolean) -> Unit,
    onIpv6Toggle: (Boolean) -> Unit,
    onAutoStartToggle: (Boolean) -> Unit,
    onReopenOnboarding: () -> Unit,
    onShowBanner: (String) -> Unit,
    onExportConfig: () -> String,
    onExportCompactConfig: () -> String,
    onImportConfig: (String) -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isTr = settings.appLanguage == AppLanguage.TR

    // Accordion section state — keeps Settings compact & scannable on 1 screen
    var expandedSection by remember { mutableStateOf<String?>(null) }
    var appPickerMode by remember { mutableStateOf<String?>(null) } // "split" or "trigger"

    var searchQuery by remember { mutableStateOf("") }
    var showSystemApps by remember { mutableStateOf(false) }
    var customDohDraft by remember(settings.customDohUrl) { mutableStateOf(settings.customDohUrl) }
    var newExcludedDomain by remember { mutableStateOf("") }
    var newBlockedDomain by remember { mutableStateOf("") }
    var newTrustedSsid by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var showQrShareDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        onRefreshWifiState()
    }

    LaunchedEffect(Unit) {
        onRefreshBattery()
        onRefreshUsageAccess()
        onRefreshWifiState()
    }

    LaunchedEffect(appPickerMode) {
        if (appPickerMode != null) {
            onLoadApps()
        }
    }

    val activePackageSet = if (appPickerMode == "trigger") settings.appTriggerPackages else settings.selectedPackages

    val filteredApps = remember(installedApps, searchQuery, showSystemApps, activePackageSet) {
        installedApps
            .filter { showSystemApps || !it.isSystem || activePackageSet.contains(it.packageName) }
            .filter {
                searchQuery.isBlank() ||
                    it.label.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<InstalledAppItem> { activePackageSet.contains(it.packageName) }
                    .thenBy { it.label.lowercase() }
            )
    }

    if (appPickerMode != null) {
        val isTriggerPicker = appPickerMode == "trigger"
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { appPickerMode = null },
            sheetState = sheetState,
            containerColor = if (palette.isDark) Color(0xFF0A0A0C) else palette.bgSurface,
            contentColor = palette.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.84f)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isTriggerPicker) {
                            if (isTr) "Tetikleyici Uygulamalar (${activePackageSet.size})" else "Trigger Apps (${activePackageSet.size})"
                        } else {
                            if (isTr) "Uygulama Seç (${activePackageSet.size})" else "Select Apps (${activePackageSet.size})"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    TextButton(onClick = { appPickerMode = null }) {
                        Text(if (isTr) "Tamam" else "Done", color = palette.accentText, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchAppsPlaceholder) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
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
                        onClick = {
                            if (isTriggerPicker) onSelectPopularTriggerApps() else onSelectPopularApps()
                        },
                        label = { Text("+ Discord/Roblox", fontSize = 12.sp) }
                    )
                    if (activePackageSet.isNotEmpty()) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                if (isTriggerPicker) onClearTriggerApps() else onClearSelectedApps()
                            },
                            label = { Text(strings.clearChip, fontSize = 12.sp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                if (appsLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.accentSolid)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            val checked = activePackageSet.contains(app.packageName)
                            val onToggle = {
                                if (isTriggerPicker) onToggleTriggerPackage(app.packageName)
                                else onTogglePackage(app.packageName)
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .applePressFeedback(pressedScale = 0.985f, hapticOnPress = true, onClick = onToggle),
                                color = if (checked) palette.accentContainer.copy(alpha = 0.55f) else palette.bgSurface,
                                border = BorderStroke(0.75.dp, if (checked) palette.accentSolid else palette.borderHairline),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(checked = checked, onCheckedChange = { onToggle() })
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
                                        Text(app.packageName, color = palette.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQrShareDialog) {
        val compactPayload = remember(settings) { onExportCompactConfig() }
        val qrMatrix = remember(compactPayload) { QrCodeHelper.encodeMatrix(compactPayload) }
        AlertDialog(
            onDismissRequest = { showQrShareDialog = false },
            containerColor = if (palette.isDark) Color(0xFF0A0A0C) else palette.bgSurface,
            title = {
                Text(
                    text = if (isTr) "QR Kod ile Ayar Paylaş" else "Share Settings via QR",
                    color = palette.textPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (qrMatrix != null) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .padding(14.dp)
                                    .size(220.dp)
                            ) {
                                val cell = size.width / qrMatrix.size
                                for (y in 0 until qrMatrix.size) {
                                    for (x in 0 until qrMatrix.size) {
                                        if (qrMatrix.get(x, y)) {
                                            drawRect(
                                                color = Color.Black,
                                                topLeft = Offset(x * cell, y * cell),
                                                size = Size(cell + 0.5f, cell + 0.5f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            text = if (isTr) "Diğer telefonda kamerayla okutup kopyalanan metni İçe Aktar'a yapıştır." else "Scan with another phone and paste into Import.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    } else {
                        Text(
                            text = if (isTr) "QR üretilemedi." else "Could not generate QR.",
                            color = palette.statusError
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(compactPayload))
                        onShowBanner(if (isTr) "Ayar JSON'u kopyalandı." else "Config JSON copied.")
                        showQrShareDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentSolid,
                        contentColor = palette.accentOnSolid
                    )
                ) {
                    Text(if (isTr) "JSON Kopyala" else "Copy JSON", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQrShareDialog = false }) {
                    Text(if (isTr) "Kapat" else "Close")
                }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = if (palette.isDark) Color(0xFF0A0A0C) else palette.bgSurface,
            title = { Text(strings.importBtn, color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("OpenDPI JSON") },
                    shape = RoundedCornerShape(12.dp),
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
                    Text(if (isTr) "İptal" else "Cancel")
                }
            }
        )
    }

    val activeDns = DnsProviders.findById(settings.dnsProviderId)
    val dnsSummary = if (settings.dohEnabled) "${activeDns.fallbackPlainIp} • DoH" else activeDns.fallbackPlainIp
    val splitSummary = when (settings.splitTunnelMode) {
        SplitTunnelMode.ALL_APPS -> if (isTr) "Tümü" else "All"
        SplitTunnelMode.EXCLUDE_SELECTED -> if (isTr) "${settings.selectedPackages.size} hariç" else "${settings.selectedPackages.size} excl."
        SplitTunnelMode.INCLUDE_SELECTED -> if (isTr) "${settings.selectedPackages.size} seçili" else "${settings.selectedPackages.size} incl."
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = navBottom + 136.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.settingsTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
        }

        // Compact 1-tap AMOLED Accent Skin Strip right at top
        item {
            AmoledSection {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AccentSkin.entries.forEach { skin ->
                        val swatch = skinPreviewColor(skin, palette.isDark)
                        val selected = settings.accentSkin == skin
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.applePressFeedback(
                                pressedScale = 0.92f,
                                hapticOnPress = true,
                                onClick = { onSkinChange(skin) }
                            )
                        ) {
                            Surface(
                                modifier = Modifier.size(38.dp),
                                shape = CircleShape,
                                color = swatch,
                                border = BorderStroke(
                                    width = if (selected) 2.5.dp else 0.75.dp,
                                    color = if (selected) palette.textPrimary else palette.borderHairline
                                )
                            ) {
                                if (selected) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = palette.accentOnSolid,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isTr) skin.labelTr else skin.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) palette.textPrimary else palette.textSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Show battery warning banner ONLY when action is needed
        if (!batteryExempt) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = palette.bgSurface),
                    border = BorderStroke(0.75.dp, palette.statusWarning.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.statusWarning.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = palette.statusWarning, modifier = Modifier.size(19.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.batteryWarnTitle, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(strings.batteryWarnDesc, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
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
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(strings.removeLimit, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Group 1: Network & Protection Accordion
        item {
            AmoledSection(title = if (isTr) "Ağ ve Koruma" else "Network & Protection") {
                // 1. DNS & DoH
                AccordionRow(
                    icon = Icons.Rounded.Dns,
                    iconTint = palette.accentText,
                    title = strings.dnsSectionTitle,
                    badge = dnsSummary,
                    expanded = expandedSection == "dns",
                    onToggle = { expandedSection = if (expandedSection == "dns") null else "dns" }
                ) {
                    SettingSwitchRow(
                        title = strings.dohToggleTitle,
                        subtitle = strings.dohToggleDesc,
                        checked = settings.dohEnabled,
                        onCheckedChange = onDohToggle
                    )
                    if (settings.dohEnabled) {
                        HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 8.dp))
                        SettingSwitchRow(
                            title = strings.hijackDnsTitle,
                            subtitle = strings.hijackDnsDesc,
                            checked = settings.hijackAllDns,
                            onCheckedChange = onHijackDnsToggle
                        )
                    }
                    HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 10.dp))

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
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = palette.accentSolid)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.measuringText, fontSize = 12.sp)
                            } else {
                                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(14.dp), tint = palette.accentText)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.findFastestDns, fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    val latencyByProvider = remember(dnsBenchmarks) { dnsBenchmarks.associateBy { it.providerId } }
                    DnsProviders.all.forEach { provider ->
                        val chosen = settings.dnsProviderId == provider.id
                        val bench = latencyByProvider[provider.id]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .applePressFeedback(pressedScale = 0.985f, hapticOnPress = true, onClick = { onSelectDnsProvider(provider.id) })
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = chosen, onClick = { onSelectDnsProvider(provider.id) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.name, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(provider.subtitle, color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                            if (bench != null) {
                                Text(
                                    text = if (bench.reachable) "${bench.latencyMs} ms" else "Err",
                                    color = if (bench.reachable) palette.statusSuccess else palette.statusError,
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
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = { onCustomDohUrlSave(customDohDraft) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("OK")
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 8.dp))

                // 2. AdBlocker with inline quick switch
                AccordionRow(
                    icon = Icons.Rounded.Block,
                    iconTint = palette.accentText,
                    title = strings.adBlockTitle,
                    badge = if (settings.adBlockEnabled) "${vpnState.blockedAdsCount} ${if (isTr) "engelli" else "blocked"}" else (if (isTr) "Kapalı" else "Off"),
                    expanded = expandedSection == "adblock",
                    onToggle = { expandedSection = if (expandedSection == "adblock") null else "adblock" }
                ) {
                    SettingSwitchRow(
                        title = strings.adBlockToggleTitle,
                        subtitle = strings.adBlockToggleDesc,
                        checked = settings.adBlockEnabled,
                        onCheckedChange = onAdBlockToggle
                    )
                    if (settings.adBlockEnabled) {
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
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    if (newBlockedDomain.isNotBlank()) {
                                        onAddCustomBlockedDomain(newBlockedDomain)
                                        newBlockedDomain = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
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

                HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 8.dp))

                // 3. Excluded Domains (CDN / Banking Whitelist)
                AccordionRow(
                    icon = Icons.Rounded.Public,
                    iconTint = palette.accentText,
                    title = strings.excludedDomainsTitle,
                    badge = "${settings.excludedDomains.size} ${if (isTr) "site" else "sites"}",
                    expanded = expandedSection == "excluded",
                    onToggle = { expandedSection = if (expandedSection == "excluded") null else "excluded" }
                ) {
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
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                if (newExcludedDomain.isNotBlank()) {
                                    onAddExcludedDomain(newExcludedDomain)
                                    newExcludedDomain = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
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

                HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 8.dp))

                // 4. Split Tunneling + Full-height Searchable App Picker Sheet
                AccordionRow(
                    icon = Icons.Rounded.Apps,
                    iconTint = palette.accentText,
                    title = strings.splitSectionTitle,
                    badge = splitSummary,
                    expanded = expandedSection == "split",
                    onToggle = { expandedSection = if (expandedSection == "split") null else "split" }
                ) {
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
                                .applePressFeedback(pressedScale = 0.985f, hapticOnPress = true, onClick = { onSplitModeChange(mode) })
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = settings.splitTunnelMode == mode, onClick = { onSplitModeChange(mode) })
                            Column {
                                Text(title, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(desc, color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    if (settings.splitTunnelMode != SplitTunnelMode.ALL_APPS) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { appPickerMode = "split" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentSolid,
                                contentColor = palette.accentOnSolid
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .applePressFeedback(pressedScale = 0.97f)
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isTr) "Uygulamaları Seç (${settings.selectedPackages.size})" else "Choose Apps (${settings.selectedPackages.size})",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 8.dp))

                // 5. Smart App-Triggered Auto-Start (e.g. Open Roblox -> Auto-Start OpenDPI)
                AccordionRow(
                    icon = Icons.Rounded.AutoAwesome,
                    iconTint = palette.accentText,
                    title = if (isTr) "Uygulama Açılınca Başlat" else "App Auto-Trigger",
                    badge = if (settings.appTriggerEnabled) {
                        "${settings.appTriggerPackages.size} ${if (isTr) "uyg." else "apps"}"
                    } else {
                        if (isTr) "Kapalı" else "Off"
                    },
                    expanded = expandedSection == "trigger",
                    onToggle = {
                        onRefreshUsageAccess()
                        expandedSection = if (expandedSection == "trigger") null else "trigger"
                    }
                ) {
                    if (!usageAccessGranted) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            color = palette.statusWarning.copy(alpha = 0.12f),
                            border = BorderStroke(0.75.dp, palette.statusWarning.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isTr) "Kullanım Erişimi İzni Gerekli" else "Usage Access Required",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = if (isTr) "Roblox veya Discord açıldığını algılamak için Android kullanım izni ver." else "Allow Android usage access to detect when selected apps launch.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (isTr) "İzin Ver" else "Grant", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    SettingSwitchRow(
                        title = if (isTr) "Akıllı Otomatik Başlatma" else "Smart Auto-Start",
                        subtitle = if (isTr) "Seçtiğin oyun/uygulama (Roblox, Discord vb.) açılınca OpenDPI otomatik başlar" else "Automatically starts OpenDPI when chosen apps open",
                        checked = settings.appTriggerEnabled,
                        onCheckedChange = onAppTriggerToggle
                    )

                    if (settings.appTriggerEnabled) {
                        HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 8.dp))
                        SettingSwitchRow(
                            title = if (isTr) "Çıkınca Otomatik Kapat" else "Auto-Stop on Exit",
                            subtitle = if (isTr) "Seçili uygulamadan çıkınca 8 saniye sonra bağlantıyı kapatır" else "Stops connection 8s after leaving selected apps",
                            checked = settings.appTriggerAutoStop,
                            onCheckedChange = onAppTriggerAutoStopToggle
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { appPickerMode = "trigger" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentSolid,
                                contentColor = palette.accentOnSolid
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .applePressFeedback(pressedScale = 0.97f)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isTr) "Tetikleyici Uygulamaları Seç (${settings.appTriggerPackages.size})" else "Pick Trigger Apps (${settings.appTriggerPackages.size})",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 8.dp))

                // 6. Zero-cost Trusted Wi-Fi Auto-Pause Rules
                AccordionRow(
                    icon = Icons.Rounded.Wifi,
                    iconTint = palette.accentText,
                    title = if (isTr) "Güvenilir Wi-Fi (Oto Duraklat)" else "Trusted Wi-Fi (Auto-Pause)",
                    badge = if (settings.trustedWifiEnabled) {
                        "${settings.trustedWifiSsids.size} ${if (isTr) "ağ" else "nets"}"
                    } else {
                        if (isTr) "Kapalı" else "Off"
                    },
                    expanded = expandedSection == "trusted_wifi",
                    onToggle = {
                        onRefreshWifiState()
                        expandedSection = if (expandedSection == "trusted_wifi") null else "trusted_wifi"
                    }
                ) {
                    if (!locationPermissionGranted) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            color = palette.statusWarning.copy(alpha = 0.12f),
                            border = BorderStroke(0.75.dp, palette.statusWarning.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isTr) "Wi-Fi Adı İçin Konum İzni" else "Location Permission for SSID",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = if (isTr) "Android yalnızca bağlı Wi-Fi adını okumak için konum izni ister; konum hiçbir yere gönderilmez." else "Android requires location access solely to read the active Wi-Fi name.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (isTr) "İzin Ver" else "Allow", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    SettingSwitchRow(
                        title = if (isTr) "Güvenilir Wi-Fi'de Otomatik Duraklat" else "Auto-Pause on Trusted Wi-Fi",
                        subtitle = if (isTr) "Seçtiğin sansürsüz Wi-Fi ağına bağlanınca OpenDPI otomatik duraklatılır (sıfır ek pil yükü)" else "Pauses OpenDPI automatically when joining a trusted Wi-Fi",
                        checked = settings.trustedWifiEnabled,
                        onCheckedChange = onTrustedWifiToggle
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newTrustedSsid,
                            onValueChange = { newTrustedSsid = it },
                            placeholder = { Text(if (isTr) "Wi-Fi adı (SSID)" else "Wi-Fi name (SSID)", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                if (newTrustedSsid.isNotBlank()) {
                                    onAddTrustedWifi(newTrustedSsid)
                                    newTrustedSsid = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.addBtn)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    FilterChip(
                        selected = false,
                        onClick = {
                            if (!locationPermissionGranted) {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            } else {
                                onAddCurrentWifi()
                            }
                        },
                        label = {
                            Text(
                                text = if (currentWifiSsid != null) {
                                    if (isTr) "+ Mevcut Wi-Fi ($currentWifiSsid)" else "+ Current Wi-Fi ($currentWifiSsid)"
                                } else {
                                    if (isTr) "+ Mevcut Wi-Fi'yi Ekle" else "+ Add Current Wi-Fi"
                                },
                                fontSize = 12.sp
                            )
                        }
                    )

                    if (settings.trustedWifiSsids.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            settings.trustedWifiSsids.sorted().forEach { ssid ->
                                InputChip(
                                    selected = false,
                                    onClick = { onRemoveTrustedWifi(ssid) },
                                    label = { Text(ssid, fontSize = 12.sp) },
                                    trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = palette.borderHairline)
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingSwitchRow(
                        title = if (isTr) "Ağ Değişince Oto Yenile & Uyum Sağla" else "Auto-Refresh & Adapt on Switch",
                        subtitle = if (isTr) "Wi-Fi ↔ Mobil/Hotspot geçişinde bağlantıyı tazeler ve gerekirse en hızlı profile geçer" else "Refreshes sockets & switches to fastest profile on network change",
                        checked = settings.autoAdaptNetwork,
                        onCheckedChange = onAutoAdaptToggle
                    )
                }

                HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 8.dp))

                // 7. Optional LAN Gateway (Share OpenDPI SOCKS5 to Wi-Fi/Hotspot devices)
                AccordionRow(
                    icon = Icons.Rounded.Wifi,
                    iconTint = palette.accentText,
                    title = if (isTr) "Ev Ağı Geçidi (LAN Paylaşımı)" else "Home LAN Gateway (Optional)",
                    badge = if (settings.lanShareEnabled) (if (isTr) "Açık" else "On") else (if (isTr) "Kapalı" else "Off"),
                    expanded = expandedSection == "lan_share",
                    onToggle = { expandedSection = if (expandedSection == "lan_share") null else "lan_share" }
                ) {
                    SettingSwitchRow(
                        title = if (isTr) "Yerel Ağda Paylaş (İsteğe Bağlı)" else "Share on Local Network (Optional)",
                        subtitle = if (isTr) "Aynı Wi-Fi/Hotspot'taki PC, PS5 veya Smart TV bu telefon üzerinden bağlanır (0 MB ek yük)" else "Let PC, PS5 or Smart TV on the same Wi-Fi/Hotspot route via this phone",
                        checked = settings.lanShareEnabled,
                        onCheckedChange = onLanShareToggle
                    )
                    if (settings.lanShareEnabled) {
                        val socksAddr = "${localLanIp ?: "192.168.43.1"}:${if (vpnState.activeSocksPort > 0) vpnState.activeSocksPort else 10808}"
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = palette.bgControl,
                            border = BorderStroke(0.75.dp, palette.accentSolid.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isTr) "SOCKS5 Proxy Adresi" else "SOCKS5 Proxy Address",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                    Text(
                                        text = socksAddr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accentText
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(socksAddr))
                                        onShowBanner(if (isTr) "Kopyalandı: $socksAddr" else "Copied: $socksAddr")
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (isTr) "Kopyala" else "Copy", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Group 2: Appearance, Language & System Accordion
        item {
            val themeSummary = when (settings.themeMode) {
                ThemeMode.DARK -> "AMOLED"
                ThemeMode.LIGHT -> strings.themeLight
                ThemeMode.SYSTEM -> strings.themeSystem
            }
            AmoledSection(title = if (isTr) "Uygulama ve Sistem" else "App & System") {
                AccordionRow(
                    icon = Icons.Rounded.Palette,
                    iconTint = palette.accentText,
                    title = strings.appearanceLangTitle,
                    badge = "$themeSummary • ${settings.appLanguage.name}",
                    expanded = expandedSection == "appearance",
                    onToggle = { expandedSection = if (expandedSection == "appearance") null else "appearance" }
                ) {
                    Text(strings.themeLabel, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.bgControl)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppleSegmentButton("AMOLED", settings.themeMode == ThemeMode.DARK, { onThemeChange(ThemeMode.DARK) }, Modifier.weight(1f))
                        AppleSegmentButton(strings.themeLight, settings.themeMode == ThemeMode.LIGHT, { onThemeChange(ThemeMode.LIGHT) }, Modifier.weight(1f))
                        AppleSegmentButton(strings.themeSystem, settings.themeMode == ThemeMode.SYSTEM, { onThemeChange(ThemeMode.SYSTEM) }, Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.languageLabel, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.bgControl)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppleSegmentButton("Türkçe", settings.appLanguage == AppLanguage.TR, { onLanguageChange(AppLanguage.TR) }, Modifier.weight(1f))
                        AppleSegmentButton("English", settings.appLanguage == AppLanguage.EN, { onLanguageChange(AppLanguage.EN) }, Modifier.weight(1f))
                    }
                }

                HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 8.dp))

                // Optional Home Screen Widget setup row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .applePressFeedback(
                            pressedScale = 0.985f,
                            hapticOnPress = true,
                            onClick = {
                                val manager = AppWidgetManager.getInstance(context)
                                val provider = ComponentName(context, OpenDpiWidgetProvider::class.java)
                                val pinned = runCatching {
                                    if (manager.isRequestPinAppWidgetSupported) {
                                        manager.requestPinAppWidget(provider, null, null)
                                    } else {
                                        false
                                    }
                                }.getOrDefault(false)
                                if (!pinned) {
                                    onShowBanner(
                                        if (isTr) "Ana ekrana uzun bas → Widget'lar → OpenDPI yolunu izle."
                                        else "Long-press Home screen → Widgets → OpenDPI."
                                    )
                                }
                            }
                        )
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accentContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTr) "Widget Ayarla" else "Home Screen Widget",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (isTr) "İsteğe bağlı • Tek tık AMOLED ana ekran kısayolu" else "Optional • One-tap AMOLED home screen toggle",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isTr) "Ekle" else "Add",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentText,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.textTertiary, modifier = Modifier.size(18.dp))
                }

                HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 8.dp))

                AccordionRow(
                    icon = Icons.Rounded.Settings,
                    iconTint = palette.accentText,
                    title = if (isTr) "Sistem, Yedekleme & Kurulum" else "System, Backup & Setup",
                    badge = "v1.0.0",
                    expanded = expandedSection == "system",
                    onToggle = { expandedSection = if (expandedSection == "system") null else "system" }
                ) {
                    if (batteryExempt) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.statusSuccess, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.batteryActiveTitle, style = MaterialTheme.typography.labelMedium, color = palette.statusSuccess)
                        }
                    }
                    SettingSwitchRow(
                        title = strings.ipv6Title,
                        subtitle = strings.ipv6Desc,
                        checked = settings.ipv6Enabled,
                        onCheckedChange = onIpv6Toggle
                    )
                    HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 8.dp))
                    SettingSwitchRow(
                        title = strings.bootStartTitle,
                        subtitle = strings.bootStartDesc,
                        checked = settings.autoStartOnBoot,
                        onCheckedChange = onAutoStartToggle
                    )
                    HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 10.dp))
                    Text(strings.configShareTitle, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showQrShareDialog = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.accentText)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("QR", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val json = onExportConfig()
                                clipboard.setText(AnnotatedString(json))
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.exportBtn, fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.importBtn, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.accentText)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isTr) "Her Zaman Açık VPN (Android Ayarı)" else "Always-On VPN (Android Settings)")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onReopenOnboarding,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isTr) "Kurulum Sihirbazını Tekrar Aç" else "Re-open Setup Wizard")
                    }
                }
            }
        }
    }
}

@Composable
private fun AccordionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    badge: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MotionTokens.stateTween(),
        label = "accordionChevron"
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .applePressFeedback(pressedScale = 0.985f, hapticOnPress = true, onClick = onToggle)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accentContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = rotation }
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(MotionTokens.stateTween()) + expandVertically(MotionTokens.transitionTween()),
            exit = fadeOut(MotionTokens.stateTween()) + shrinkVertically(MotionTokens.transitionTween())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp)
            ) {
                content()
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
            Text(subtitle, color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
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
    isTr: Boolean,
    logs: List<LogEntry>,
    dnsQueries: List<DnsQueryLog>,
    excludedDomains: Set<String>,
    blockedDomains: Set<String>,
    onClear: () -> Unit,
    onClearDns: () -> Unit,
    onBlockDnsDomain: (String) -> Unit,
    onBypassDnsDomain: (String) -> Unit,
    onCopied: () -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    val clipboard = LocalClipboardManager.current
    var showDnsMonitor by remember { mutableStateOf(false) }
    var levelFilter by remember { mutableStateOf("ALL") }
    var logSearch by remember { mutableStateOf("") }

    val filteredLogs = remember(logs, levelFilter, logSearch) {
        val byLevel = when (levelFilter) {
            "WARN" -> logs.filter { it.level == "WARN" || it.level == "ERROR" }
            "ERROR" -> logs.filter { it.level == "ERROR" }
            else -> logs
        }
        val q = logSearch.trim()
        if (q.isEmpty()) byLevel
        else byLevel.filter {
            it.message.contains(q, ignoreCase = true) ||
                it.level.contains(q, ignoreCase = true) ||
                it.timestamp.contains(q, ignoreCase = true)
        }
    }

    val filteredDns = remember(dnsQueries, logSearch) {
        val q = logSearch.trim()
        if (q.isEmpty()) dnsQueries
        else dnsQueries.filter { it.domain.contains(q, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 104.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.logsTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                Text(
                    text = if (showDnsMonitor) {
                        if (isTr) "Tek tıkla reklam engelle veya DPI muafiyetine ekle" else "One-tap block ads or whitelist domain"
                    } else strings.logsDesc,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
            }
            Row {
                if (!showDnsMonitor) {
                    IconButton(
                        onClick = {
                            val text = filteredLogs.joinToString("\n") { "[${it.timestamp}] [${it.level}] ${it.message}" }
                            clipboard.setText(AnnotatedString(text))
                            onCopied()
                        },
                        enabled = filteredLogs.isNotEmpty()
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = palette.accentText)
                    }
                }
                IconButton(onClick = { if (showDnsMonitor) onClearDns() else onClear() }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear", tint = palette.textSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Primary Mode Switcher: Engine Logs vs Live DNS Traffic Monitor
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.bgControl)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AppleSegmentButton(
                label = if (isTr) "Motor Günlüğü (${logs.size})" else "Engine Logs (${logs.size})",
                selected = !showDnsMonitor,
                onClick = { showDnsMonitor = false },
                modifier = Modifier.weight(1f)
            )
            AppleSegmentButton(
                label = if (isTr) "Canlı DNS (${dnsQueries.size})" else "Live DNS (${dnsQueries.size})",
                selected = showDnsMonitor,
                onClick = { showDnsMonitor = true },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Compact Search Bar (works for both Logs & Live DNS)
        OutlinedTextField(
            value = logSearch,
            onValueChange = { logSearch = it },
            placeholder = {
                Text(
                    text = if (showDnsMonitor) {
                        if (isTr) "Domain ara (ör. roblox, discord)..." else "Search domain..."
                    } else {
                        if (isTr) "Günlükte ara..." else "Search logs..."
                    },
                    fontSize = 13.sp,
                    color = palette.textTertiary
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                if (logSearch.isNotEmpty()) {
                    IconButton(onClick = { logSearch = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (!showDnsMonitor) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bgControl)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppleSegmentButton(
                    label = if (isTr) "Tümü" else "All",
                    selected = levelFilter == "ALL",
                    onClick = { levelFilter = "ALL" },
                    modifier = Modifier.weight(1f)
                )
                AppleSegmentButton(
                    label = if (isTr) "Uyarı" else "Warn",
                    selected = levelFilter == "WARN",
                    onClick = { levelFilter = "WARN" },
                    modifier = Modifier.weight(1f)
                )
                AppleSegmentButton(
                    label = if (isTr) "Hata" else "Error",
                    selected = levelFilter == "ERROR",
                    onClick = { levelFilter = "ERROR" },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier.fillMaxSize(),
            colors = CardDefaults.cardColors(containerColor = palette.logBackground),
            border = BorderStroke(0.75.dp, palette.borderHairline),
            shape = RoundedCornerShape(16.dp)
        ) {
            if (showDnsMonitor) {
                if (filteredDns.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 28.dp)
                        ) {
                            Icon(Icons.Rounded.Dns, contentDescription = null, tint = palette.textTertiary, modifier = Modifier.size(30.dp))
                            Text(
                                text = if (logSearch.isNotBlank()) {
                                    if (isTr) "\"$logSearch\" için eşleşen DNS sorgusu yok." else "No matching DNS queries for \"$logSearch\"."
                                } else {
                                    if (isTr) "Henüz DNS sorgusu yok.\nOpenDPI bağlıyken canlı akış burada görünür." else "No DNS queries yet.\nLive traffic appears here when connected."
                                },
                                color = palette.textSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredDns.asReversed()) { q ->
                            val statusColor = when (q.outcome) {
                                DnsQueryOutcome.BLOCKED -> palette.statusError
                                DnsQueryOutcome.CACHED -> palette.statusInfo
                                DnsQueryOutcome.ALLOWED -> palette.statusSuccess
                                DnsQueryOutcome.FAILED -> palette.statusWarning
                            }
                            val statusTag = when (q.outcome) {
                                DnsQueryOutcome.BLOCKED -> if (isTr) "ENGELLİ" else "BLOCKED"
                                DnsQueryOutcome.CACHED -> "RAM <1 ms"
                                DnsQueryOutcome.ALLOWED -> "${q.latencyMs} ms"
                                DnsQueryOutcome.FAILED -> "ERR"
                            }
                            val isAlreadyBlocked = blockedDomains.contains(q.domain)
                            val isAlreadyExcluded = excludedDomains.contains(q.domain)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.bgControl)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = q.domain,
                                        color = palette.textPrimary,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(q.timestamp, color = palette.textTertiary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                        Text(statusTag, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                IconButton(
                                    onClick = { onBypassDnsDomain(q.domain) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Public,
                                        contentDescription = if (isTr) "DPI Muafiyeti" else "Whitelist",
                                        tint = if (isAlreadyExcluded) palette.accentText else palette.textTertiary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onBlockDnsDomain(q.domain) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Block,
                                        contentDescription = if (isTr) "Engelle" else "Block",
                                        tint = if (isAlreadyBlocked || q.outcome == DnsQueryOutcome.BLOCKED) palette.statusError else palette.textTertiary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (filteredLogs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 28.dp)
                        ) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = palette.textTertiary, modifier = Modifier.size(30.dp))
                            Text(
                                text = if (logSearch.isNotBlank()) {
                                    if (isTr) "\"$logSearch\" ile eşleşen kayıt bulunamadı." else "No logs matching \"$logSearch\"."
                                } else strings.logsEmpty,
                                color = palette.textSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredLogs.asReversed()) { entry ->
                            val msgLower = entry.message.lowercase(Locale.US)
                            val (badgeLabel, badgeColor, textColor) = when {
                                entry.level == "ERROR" -> Triple("HATA", palette.statusError, Color(0xFFFF9A94))
                                entry.level == "WARN" -> Triple("UYARI", palette.statusWarning, Color(0xFFFFD38C))
                                msgLower.contains("direct udp") || msgLower.contains("aktif") || msgLower.contains("tamamlandı") ->
                                    Triple("OK", palette.statusSuccess, Color(0xFFF5F5F7))
                                msgLower.contains("dns") || msgLower.contains("doh") || msgLower.contains("wi-fi") || msgLower.contains("ağ") || msgLower.contains("tetikleyici") ->
                                    Triple("AĞ", palette.statusInfo, Color(0xFFD6F1FF))
                                msgLower.contains("profil") || msgLower.contains("byedpi") ->
                                    Triple("MOTOR", palette.accentText, Color(0xFFF5F5F7))
                                else -> Triple("BİLGİ", palette.textSecondary, Color(0xFFE5E5EA))
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0A0A0D))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = badgeColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(0.5.dp, badgeColor.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = badgeLabel,
                                            color = badgeColor,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = entry.timestamp,
                                        color = palette.textTertiary,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.5.sp
                                    )
                                }
                                Text(
                                    text = entry.message,
                                    color = textColor,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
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
