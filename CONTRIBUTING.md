# OpenDPI'a Katkıda Bulunma

OpenDPI tamamen açık kaynak (MIT Lisansı) bir Android DPI bypass projesidir. Katkılarınızı bekliyoruz!

## Geliştirme Ortamı
- JDK 17 veya 21
- Android SDK 35 (`compileSdk = 35`, `minSdk = 26`)
- Android NDK `27.3.13750724`

## Test ve Derleme
```bash
# Birim testlerini çalıştır
./gradlew testDebugUnitTest

# Debug ve Release APK üret
./gradlew assembleDebug assembleRelease
```

## Pull Request Kuralları
1. Yeni özellik veya hata düzeltmeleri için mutlaka birim testi ekleyin.
2. Yeni İSS profilleri eklerken hangi sağlayıcıda (Wi-Fi/Mobil) test edildiğini PR açıklamasında belirtin.
3. Kişisel anahtar (`.keystore`, `local.properties`) dosyalarını asla commit etmeyin.
