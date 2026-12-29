# OpenDPI — Android Açık Kaynak, Düşük Ping & Hız Kayıpsız DPI Bypass

**OpenDPI**, Android (8.0–15) cihazlar için **root gerektirmeyen**, uzak VPN sunucusu kullanmadan doğrudan cihaz içi yerel tünel ile DPI ve DNS engellemelerini aşan **%100 açık kaynak (MIT)** bir uygulamadır.

## Özellikler
- **Sıfır Hız Kaybı & Minimum Ping (ms):**
  - Uzak VPN sunucusu yok; trafik telefonunun kendi Wi-Fi / 4.5G / 5G arayüzünden doğrudan çıkar.
  - Native C motorları (`hev-socks5-tunnel` / lwIP + `byedpi/ciadpi`), `arm64-v8a`, `armeabi-v7a`, `x86_64` ve 16 KB page-size uyumlu.
  - `1 ms` split zamanlayıcısı (`-z 1`), 0 ms ek gecikmeli TLS Record Split (`-r 1+s`) önceliği ve `1 MB` UDP tamponu (Roblox & Discord sesli sohbette sıfır jitter/paket kaybı).
- **Dahili Şifreli DNS (DoH) + Port 53 Koruması + DNS Hız Testi:**
  - İSS'lerin düz UDP 53 DNS zehirlemesini tamamen engeller.
  - Cloudflare, Google, Quad9, AdGuard veya **özel DoH URL** (NextDNS, ControlD, Mullvad vb.) desteği.
  - Önceden ısıtılmış HTTP/2 bağlantısı + bellek içi TTL önbelleği (<1 ms) + tek tuşla **"En Hızlı DNS'i Bul"** testi.
- **Wi-Fi / Mobil Veri Otomatik Profil Geçişi:**
  - Ev Wi-Fi'si ve mobil veri (4.5G/5G) için ayrı DPI profili seç; ağ değişince OpenDPI profili otomatik değiştirip DoH soketlerini anında tazeler.
- **Canlı Erişim & Ping Testi + Otomatik En İyi Profil Bulucu:**
  - Ana ekrandan Discord, Roblox, YouTube, Wikipedia, Cloudflare veya dilediğin özel adresi canlı test et ve gerçek `ms` değerini gör.
- **Uygulama Bazlı Yönlendirme (Split Tunneling):**
  - Gerçek uygulama ikonları, arama, sistem uygulaması filtresi ve tek tıkla `+ Discord/Roblox` seçimi.
- **Arka Plan Koruması & Kolay Kontrol:**
  - Hızlı Ayarlar Karesi (Quick Settings Tile), bildirimden Yenile/Durdur kontrolü, otomatik motor kurtarma (watchdog), pil kısıtlaması kaldırma yardımcısı ve **JSON yapılandırma içe/dışa aktarma**.

## Kaynak Koddan Derleme

Gereksinimler: JDK 17/21, Android SDK 35, Android NDK `27.3.13750724`.

```bash
# Birim testlerini çalıştır
./gradlew testDebugUnitTest

# Debug ve Release APK derle
./gradlew assembleDebug assembleRelease
```

Derlenen APK dosyaları:
- `app/build/outputs/apk/release/app-release.apk`
- `app/build/outputs/apk/debug/app-debug.apk`

## Lisans
Bu proje [MIT Lisansı](LICENSE) altında lisanslanmıştır. Üçüncü parti açık kaynak bileşenler için [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) dosyasına bakın.
