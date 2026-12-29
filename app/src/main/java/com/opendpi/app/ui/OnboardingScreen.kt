package com.opendpi.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.opendpi.app.model.AccentSkin
import com.opendpi.app.model.AppLanguage
import com.opendpi.app.model.AppSettings
import com.opendpi.app.model.DpiProfiles
import com.opendpi.app.model.ProfileTestResult
import com.opendpi.app.ui.components.AmoledSection
import com.opendpi.app.ui.components.MotionTokens
import com.opendpi.app.ui.components.applePressFeedback
import com.opendpi.app.ui.theme.LocalOpenDpiPalette
import com.opendpi.app.ui.theme.LocalReducedMotion
import com.opendpi.app.ui.theme.skinPreviewColor

@Composable
fun OnboardingScreen(
    settings: AppSettings,
    batteryExempt: Boolean,
    testResults: List<ProfileTestResult>,
    isTestingProfiles: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onSkinChange: (AccentSkin) -> Unit,
    onRunAutoTest: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onFinish: (startImmediately: Boolean) -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    val reducedMotion = LocalReducedMotion.current
    val isTr = settings.appLanguage == AppLanguage.TR
    var step by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top progress pills + Skip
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
                        animationSpec = MotionTokens.stateTween(),
                        label = "dotWidth"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(if (active) palette.accentSolid else palette.borderStrong)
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

        // Step content with GPU-only scale(0.96 -> 1) + fade transition (never scale(0))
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
                    val enter = if (reducedMotion) {
                        fadeIn(MotionTokens.transitionTween())
                    } else {
                        fadeIn(MotionTokens.transitionTween()) + scaleIn(
                            initialScale = 0.96f,
                            animationSpec = MotionTokens.transitionTween()
                        )
                    }
                    enter togetherWith fadeOut(MotionTokens.stateTween())
                },
                label = "onboardingStep"
            ) { currentStep ->
                when (currentStep) {
                    0 -> WelcomeStep(
                        isTr = isTr,
                        currentLang = settings.appLanguage,
                        currentSkin = settings.accentSkin,
                        onLanguageChange = onLanguageChange,
                        onSkinChange = onSkinChange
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

        // Bottom controls (exactly 1 filled primary CTA per step)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                .height(52.dp)
                                .applePressFeedback(pressedScale = 0.97f, hapticOnPress = true),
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
                            .applePressFeedback(pressedScale = 0.97f, hapticOnPress = true),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentSolid,
                            contentColor = palette.accentOnSolid
                        ),
                        shape = RoundedCornerShape(14.dp)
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
                        .applePressFeedback(pressedScale = 0.97f, hapticOnPress = true),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentSolid,
                        contentColor = palette.accentOnSolid
                    ),
                    shape = RoundedCornerShape(14.dp)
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
                            text = if (isTr) "Başlatmadan Geç" else "Skip Start",
                            color = palette.textSecondary
                        )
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
    currentSkin: AccentSkin,
    onLanguageChange: (AppLanguage) -> Unit,
    onSkinChange: (AccentSkin) -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.size(80.dp),
            shape = CircleShape,
            color = palette.accentContainer,
            border = BorderStroke(1.5.dp, palette.accentSolid)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = palette.accentText,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isTr) "OpenDPI'a Hoş Geldin" else "Welcome to OpenDPI",
                style = MaterialTheme.typography.headlineLarge,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isTr) {
                    "Discord, Roblox ve engellenmiş tüm uygulamalara hız kaybı olmadan eriş."
                } else {
                    "Access Discord, Roblox, and DPI-blocked apps with zero speed loss."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }

        // Language chips + AMOLED Skin swatches right on Welcome!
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

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccentSkin.entries.forEach { skin ->
                val swatch = skinPreviewColor(skin, palette.isDark)
                val selected = skin == currentSkin
                Surface(
                    modifier = Modifier
                        .size(if (selected) 38.dp else 32.dp)
                        .applePressFeedback(pressedScale = 0.9f, hapticOnPress = true, onClick = { onSkinChange(skin) }),
                    shape = CircleShape,
                    color = swatch,
                    border = BorderStroke(
                        width = if (selected) 2.5.dp else 1.dp,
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
            }
        }

        // Single clean grouped feature surface (zero repeated card-grid clutter)
        AmoledSection {
            OnboardingFeatureRow(
                icon = Icons.Rounded.Bolt,
                title = if (isTr) "Sıfır Hız Kaybı • MTU 1420" else "Zero Speed Loss • MTU 1420",
                subtitle = if (isTr) "Uzak sunucu yok; trafik doğrudan telefonundan çıkar." else "No remote VPN server; traffic routes directly from your phone."
            )
            HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 12.dp))
            OnboardingFeatureRow(
                icon = Icons.Rounded.Dns,
                title = if (isTr) "64-Slot Optimize Şifreli DNS (DoH)" else "64-Slot Optimized Encrypted DoH",
                subtitle = if (isTr) "ECS destekli Google DNS ile Roblox/Discord düşük ping." else "ECS-enabled Google DNS keeps game servers nearby."
            )
            HorizontalDivider(color = palette.borderHairline, modifier = Modifier.padding(vertical = 12.dp))
            OnboardingFeatureRow(
                icon = Icons.Rounded.LockOpen,
                title = if (isTr) "%100 Açık Kaynak • Root Gerekmez" else "100% Open Source • No Root",
                subtitle = if (isTr) "Yerel VpnService ile tüm cihazda güvenli çalışır." else "Runs safely via Android's built-in local VpnService."
            )
        }
    }
}

@Composable
private fun BatteryStep(
    isTr: Boolean,
    batteryExempt: Boolean
) {
    val palette = LocalOpenDpiPalette.current
    val context = LocalContext.current
    val badgeColor = if (batteryExempt) palette.statusSuccess else palette.statusWarning

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.size(80.dp),
            shape = CircleShape,
            color = badgeColor.copy(alpha = 0.14f),
            border = BorderStroke(1.5.dp, badgeColor)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (batteryExempt) Icons.Rounded.CheckCircle else Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(40.dp)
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
                "Roblox oynarken veya Discord sesli sohbetteyken Android'in OpenDPI'ı kapatmaması için pil kısıtlamasını kaldırmanı öneririz."
            } else {
                "Disable battery optimization so Android won't close OpenDPI during games or voice calls."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )

        AmoledSection {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (batteryExempt) {
                        if (isTr) "Pil kısıtlaması kaldırıldı — OpenDPI kesintisiz çalışacak!" else "Battery optimization disabled — ready!"
                    } else {
                        if (isTr) "Pil kısıtlaması şu an aktif (Önerilen: Kaldır)" else "Battery optimization active (Recommended: Disable)"
                    },
                    color = if (batteryExempt) palette.statusSuccess else palette.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                if (!batteryExempt) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .applePressFeedback(pressedScale = 0.97f, hapticOnPress = true)
                    ) {
                        Text(
                            text = if (isTr) "Pil Kısıtlamasını Kaldır" else "Disable Battery Restriction",
                            fontWeight = FontWeight.SemiBold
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
            modifier = Modifier.size(80.dp),
            shape = CircleShape,
            color = palette.accentContainer,
            border = BorderStroke(1.5.dp, palette.accentSolid)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = palette.accentText,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        Text(
            text = if (isTr) "Ağın İçin En İyi Profili Bul" else "Find Best Profile",
            style = MaterialTheme.typography.headlineLarge,
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = if (isTr) {
                "Tek tuşla test edip bulunduğun ağdaki en hızlı DPI profilini otomatik seçebilirsin."
            } else {
                "Run a quick test to pick the fastest working DPI profile for your current ISP."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )

        OutlinedButton(
            onClick = onRunAutoTest,
            enabled = !isTesting,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .applePressFeedback(pressedScale = 0.97f, hapticOnPress = true)
        ) {
            if (isTesting) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accentSolid)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isTr) "Profiller Test Ediliyor..." else "Testing Profiles...", fontWeight = FontWeight.SemiBold)
            } else {
                Text(if (isTr) "Ağımı Şimdi Test Et" else "Test My Network Now", fontWeight = FontWeight.SemiBold)
            }
        }

        if (best != null && !isTesting) {
            AmoledSection {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTr) "Önerilen En Hızlı Profil" else "Recommended Fastest Profile",
                            color = palette.accentText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(best.profileName, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${best.passedCount}/${best.totalCount} • ${best.averageLatencyMs} ms",
                            color = palette.textSecondary,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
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
                color = palette.accentText
            )
        }
    }
}

@Composable
private fun OnboardingFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val palette = LocalOpenDpiPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.accentContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
        }
    }
}
