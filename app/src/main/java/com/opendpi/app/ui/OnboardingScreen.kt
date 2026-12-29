package com.opendpi.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opendpi.app.model.AppLanguage
import com.opendpi.app.model.AppSettings
import com.opendpi.app.model.DpiProfiles
import com.opendpi.app.model.ProfileTestResult
import com.opendpi.app.ui.components.AppleSprings
import com.opendpi.app.ui.components.applePressFeedback
import com.opendpi.app.ui.theme.LocalOpenDpiPalette

@Composable
fun OnboardingScreen(
    settings: AppSettings,
    batteryExempt: Boolean,
    testResults: List<ProfileTestResult>,
    isTestingProfiles: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onRunAutoTest: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onFinish: (startImmediately: Boolean) -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    val isTr = settings.appLanguage == AppLanguage.TR
    var step by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = palette.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Step dots + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { idx ->
                        val active = idx == step
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 28.dp else 8.dp,
                            animationSpec = AppleSprings.crisp(),
                            label = "dotWidth"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(
                                    if (active) palette.emeraldPrimary else palette.borderSubtle
                                )
                        )
                    }
                }
                TextButton(onClick = { onFinish(false) }) {
                    Text(
                        text = if (isTr) "Atla" else "Skip",
                        color = palette.textSecondary
                    )
                }
            }

            // Center step content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        fadeIn(animationSpec = AppleSprings.crisp()) togetherWith
                            fadeOut(animationSpec = AppleSprings.crisp())
                    },
                    label = "onboardingStep"
                ) { currentStep ->
                    when (currentStep) {
                        0 -> WelcomeStep(
                            isTr = isTr,
                            currentLang = settings.appLanguage,
                            onLanguageChange = onLanguageChange
                        )
                        1 -> BatteryStep(
                            isTr = isTr,
                            batteryExempt = batteryExempt
                        )
                        else -> AutoProfileStep(
                            isTr = isTr,
                            selectedProfileId = settings.selectedProfileId,
                            testResults = testResults,
                            isTesting = isTestingProfiles,
                            onRunAutoTest = onRunAutoTest,
                            onSelectProfile = onSelectProfile
                        )
                    }
                }
            }

            // Bottom navigation
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step < 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (step > 0) {
                            OutlinedButton(
                                onClick = { step-- },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(if (isTr) "Geri" else "Back")
                            }
                        }
                        Button(
                            onClick = { step++ },
                            modifier = Modifier
                                .weight(if (step > 0) 1.5f else 1f)
                                .height(52.dp)
                                .applePressFeedback(pressedScale = 0.96f, hapticOnPress = true),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = if (isTr) "Devam Et" else "Continue",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = { onFinish(true) },
                        enabled = !isTestingProfiles,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .applePressFeedback(pressedScale = 0.96f, hapticOnPress = true),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = if (isTr) "Kurulumu Tamamla ve Başlat" else "Finish & Start OpenDPI",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { step-- }) {
                            Text(if (isTr) "Geri" else "Back", color = palette.textSecondary)
                        }
                        TextButton(onClick = { onFinish(false) }) {
                            Text(
                                text = if (isTr) "Başlatmadan Ana Ekrana Geç" else "Go to Home without Starting",
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    isTr: Boolean,
    currentLang: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.size(86.dp),
            shape = CircleShape,
            color = palette.emeraldPrimary.copy(alpha = 0.16f),
            border = BorderStroke(2.dp, palette.emeraldPrimary)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = palette.emeraldGlow,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        Text(
            text = if (isTr) "OpenDPI'a Hoş Geldin" else "Welcome to OpenDPI",
            style = MaterialTheme.typography.headlineLarge,
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = if (isTr) {
                "Discord, Roblox ve engellenmiş tüm uygulama/sitelere internet hızından kayıp vermeden eriş."
            } else {
                "Access Discord, Roblox, and any DPI-blocked apps or sites with zero speed loss."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = currentLang == AppLanguage.TR,
                onClick = { onLanguageChange(AppLanguage.TR) },
                label = { Text("Türkçe") }
            )
            FilterChip(
                selected = currentLang == AppLanguage.EN,
                onClick = { onLanguageChange(AppLanguage.EN) },
                label = { Text("English") }
            )
        }

        OnboardingFeatureTile(
            icon = Icons.Rounded.Bolt,
            title = if (isTr) "Sıfır Hız Kaybı & Minimum Ping" else "Zero Speed Loss & Minimum Ping",
            subtitle = if (isTr) "Uzak VPN sunucusu yok; trafik doğrudan telefonundan çıkar." else "No remote VPN server; traffic goes directly from your phone."
        )
        OnboardingFeatureTile(
            icon = Icons.Rounded.Dns,
            title = if (isTr) "Dahili Şifreli DNS (DoH)" else "Built-in Encrypted DNS (DoH)",
            subtitle = if (isTr) "İSS DNS zehirlenmesini ve port 53 müdahalesini tamamen aşar." else "Eliminates ISP DNS poisoning and port 53 hijacking."
        )
        OnboardingFeatureTile(
            icon = Icons.Rounded.LockOpen,
            title = if (isTr) "%100 Açık Kaynak • Root Gerekmez" else "100% Open Source • No Root",
            subtitle = if (isTr) "Android yerel VpnService ile tüm cihazda güvenli çalışır." else "Runs safely via Android's built-in local VpnService."
        )
    }
}

@Composable
private fun BatteryStep(
    isTr: Boolean,
    batteryExempt: Boolean
) {
    val palette = LocalOpenDpiPalette.current
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.size(86.dp),
            shape = CircleShape,
            color = (if (batteryExempt) palette.emeraldPrimary else palette.amberWarning).copy(alpha = 0.16f),
            border = BorderStroke(2.dp, if (batteryExempt) palette.emeraldPrimary else palette.amberWarning)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (batteryExempt) Icons.Rounded.CheckCircle else Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = if (batteryExempt) palette.emeraldGlow else palette.amberWarning,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        Text(
            text = if (isTr) "Arka Plan Koruması" else "Background Protection",
            style = MaterialTheme.typography.headlineLarge,
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = if (isTr) {
                "Roblox oynarken veya Discord sesli sohbetteyken Android'in OpenDPI'ı arka planda kapatmaması için pil kısıtlamasını kaldırmanı öneririz."
            } else {
                "To prevent Android (MIUI, OneUI, etc.) from killing OpenDPI during gaming or voice calls, disable battery optimization."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
            border = BorderStroke(1.dp, if (batteryExempt) palette.emeraldPrimary else palette.borderSubtle),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (batteryExempt) {
                        if (isTr) "Pil kısıtlaması kaldırıldı — OpenDPI kesintisiz çalışacak!" else "Battery optimization disabled — ready!"
                    } else {
                        if (isTr) "Şu an pil kısıtlaması aktif (İsteğe bağlı ama önerilir)" else "Battery optimization currently active (Recommended to disable)"
                    },
                    color = if (batteryExempt) palette.emeraldGlow else palette.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                if (!batteryExempt) {
                    Button(
                        onClick = {
                            runCatching {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isTr) "Pil Kısıtlamasını Kaldır" else "Disable Battery Restriction",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoProfileStep(
    isTr: Boolean,
    selectedProfileId: String,
    testResults: List<ProfileTestResult>,
    isTesting: Boolean,
    onRunAutoTest: () -> Unit,
    onSelectProfile: (String) -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    val best = testResults.firstOrNull { !it.isTesting && it.passedCount > 0 }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.size(86.dp),
            shape = CircleShape,
            color = palette.skyAccent.copy(alpha = 0.16f),
            border = BorderStroke(2.dp, palette.skyAccent)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = palette.skyAccent,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        Text(
            text = if (isTr) "Ağın İçin En İyi Profili Bul" else "Find Best Profile for Your Network",
            style = MaterialTheme.typography.headlineLarge,
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = if (isTr) {
                "Her internet sağlayıcısı farklı DPI uygular. Tek tuşla test edip ağındaki en hızlı profili otomatik seçebilirsin."
            } else {
                "Different ISPs use different DPI filters. Run a quick test to automatically pick the fastest working profile."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )

        Button(
            onClick = onRunAutoTest,
            enabled = !isTesting,
            colors = ButtonDefaults.buttonColors(containerColor = palette.skyAccent, contentColor = palette.background),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            if (isTesting) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.background)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isTr) "Profiller Test Ediliyor..." else "Testing Profiles...", fontWeight = FontWeight.Bold)
            } else {
                Text(if (isTr) "Ağımı Şimdi Test Et" else "Test My Network Now", fontWeight = FontWeight.Bold)
            }
        }

        if (best != null && !isTesting) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = palette.emeraldPrimary.copy(alpha = 0.14f)),
                border = BorderStroke(1.5.dp, palette.emeraldPrimary),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTr) "Önerilen En Hızlı Profil" else "Recommended Fastest Profile",
                            color = palette.emeraldGlow,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(best.profileName, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${best.passedCount}/${best.totalCount} • ${best.averageLatencyMs} ms",
                            color = palette.textSecondary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    OutlinedButton(
                        onClick = { onSelectProfile(best.profileId) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            if (selectedProfileId == best.profileId) {
                                if (isTr) "Seçildi" else "Selected"
                            } else {
                                if (isTr) "Seç" else "Select"
                            },
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            Text(
                text = if (isTr) {
                    "Aktif profil: ${DpiProfiles.findById(selectedProfileId).name}"
                } else {
                    "Current profile: ${DpiProfiles.findById(selectedProfileId).name}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = palette.emeraldGlow
            )
        }
    }
}

@Composable
private fun OnboardingFeatureTile(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val palette = LocalOpenDpiPalette.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
        border = BorderStroke(1.dp, palette.borderSubtle),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = palette.emeraldGlow, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
