# OpenDPI — Android Açık Kaynak, Sıfır Hız Kayıplı DPI Bypass

**OpenDPI**, Android (8.0–15) cihazlar için **root gerektirmeyen**, uzak VPN sunucusu kullanmadan doğrudan cihaz içi yerel tünel ile DPI ve DNS engellemelerini aşan **%100 açık kaynak (MIT)** ve yalnızca **`~3.0 MB`** boyutunda bir uygulamadır.

## Öne Çıkan Özellikler

- **Sıfır Atlamalı Direct UDP Fast-Path (Oyunlarda ~60 ms):**
  - Roblox RakNet UDP, Discord Ses ve HTTP/3 QUIC (Instagram/YouTube/TikTok) paketleri SOCKS5 ve `byedpi` katmanını tamamen baypas edip doğrudan gerçek çekirdek soketinden **Full-Cone NAT** + **DSCP EF** oyun önceliğiyle çıkar (`< 1 ms` yerel ek yük).
  - Native C motorları (`hev-socks5-tunnel` + özel `hev-direct-udp` + `byedpi/ciadpi`), `arm64-v8a`, `armeabi-v7a`, `x86_64` ve 16 KB page-size uyumlu.
- **Ultra Hızlı Şifreli DNS (DoH) + Sıfır Gecikmeli Reklam Engelleyici:**
  - Varsayılan `1.1.1.1` İstanbul Edge DoH (`~7 ms`), `110 ms` çift yarışlı otomatik yedekleme (Hedged Failover), açılışta RAM ön-ısıtma, Stale-While-Revalidate (SWR) önbelleği ve isteğe bağlı `<0.1 ms` yerel reklam/izleyici engelleyici.
  - Tüm port 53 DNS isteklerini şifreler; Cloudflare, Google, Quad9, AdGuard veya özel DoH URL destekler.
- **Tam `#000000` AMOLED Tasarım & Tek El Ergonomisi:**
  - 5 renk paleti (*Zümrüt, Kobalt, Mor, Kehribar, Titanyum*), **Stealth Delta** ikonu, sekmeler arası kaydırma (`HorizontalPager`), ana ekrandan tek dokunuşla Profil/DNS alt panelleri, **Standart / Oyun / Reklamsız** hazır modlar, akordeon ayarlar ve uygulama içi canlı Ping/Hız grafiği.
- **5 Net DPI Profili + Özel Profil Parametre Oluşturucu:**
  - *Akıllı Otomatik*, *Oyun & Ultra Düşük Ping*, *Superonline / Turkcell*, *Güçlü Bypass* ve tek tık bayrak çipli *Özel Profil* (+ otomatik en iyi profil test edici ve Wi-Fi/Mobil ayrı profil geçişi).
  - Instagram, TikTok, YouTube medya CDN'leri ve e-Devlet varsayılan DPI muafiyet listesinde — sıfır hız kaybı.
- **Akıllı Otomasyon & Sıfır Yük:**
  - **Uygulama Açılınca Başlat:** Roblox/Discord gibi seçtiğin uygulamalar açılınca otomatik bağlanır (isteğe bağlı çıkınca otomatik kapanır).
  - **Güvenilir Wi-Fi (Oto Duraklat):** Sansürsüz Wi-Fi ağına geçince ek servis açmadan otomatik duraklatır.
  - **Canlı DNS Monitörü & Aranabilir Günlük:** Her domain için tek tıkla Engelle veya DPI Muafiyeti ekle.
  - **Çevrimdışı QR Kod & JSON Paylaşımı**, Android **Launcher App Shortcuts**, **AMOLED Ana Ekran Widget'ı**, **Quick Settings Tile** ve **Doze/ağ geçişi otomatik toparlanma**.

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

> **Masaüstü Sürümü (Linux & Windows v1.0.0):** Android'in tüm özelliklerinin birebir masaüstü portu (yerel şifreli DoH, AdBlocker, 5 AMOLED tema, sistem proxy, uygulama tetikleyici, QR senkronizasyonu) [`desktop/`](desktop/README.md) klasöründedir (`build_ciadpi.sh` / `run.sh` / `build_windows.ps1` / `run_windows.bat`).

## Lisans
Bu proje [MIT Lisansı](LICENSE) altında lisanslanmıştır. Üçüncü parti açık kaynak bileşenler için [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) dosyasına bakın.
