# OpenDPI Desktop v1.0.0 (Linux & Windows)

OpenDPI Android'in tüm özelliklerinin **birebir masaüstü (Linux & Windows)** sürümü. Sıfır hız kaybı, sıfır root/yönetici izni, harici `pip` paketi gerektirmeyen saf Python 3 standart kütüphanesi + yerel C `ciadpi` motoru.

## Özellikler (Android v1.0.0 ile Birebir Eşitlik)
- **Yerel C DPI Bypass Motoru (`ciadpi`) + `OPENDPI_DOH_PORT` Kancası:** İSS DNS zehirlemesini root/admin olmadan yerel şifreli DoH sunucusuyla aşar.
- **Şifreli DNS (RFC 8484 DoH):** Cloudflare (`1.1.1.1`), Google (`8.8.8.8`), Quad9 (`9.9.9.9`), AdGuard (`94.140.14.14`) veya Özel DoH + `110 ms` Hedged Failover + `4096` kayıtlık RAM önbelleği.
- **Sıfır Gecikmeli Yerel Reklam & İzleyici Engelleyici:** 100+ kural + özel engelleme listesi (`<0.1 ms` yerel `NXDOMAIN`).
- **5 Seçilmiş DPI Profili + Özel Profil Parametre Oluşturucu:** Tek dokunuşlu flag butonları (`+ SNI`, `+ OOB`, `+ TLS Rec`, `+ Disorder`, `+ Fake TTL`) ve Otomatik Ağ Testi.
- **Canlı Erişim & Önce/Sonra Testi:** Discord, Roblox, Instagram, YouTube ve özel siteler için anlık ping ve Direkt vs OpenDPI karşılaştırması.
- **Akıllı Otomasyonlar:**
  - Sistem Proxy (Linux GNOME/KDE ve Windows WinINet otomatik aç/kapat + eski ayar yedeği)
  - Uygulama Açılınca Otomatik Başlat (Discord, Roblox, Vesktop, Sober) + Kapanınca 8 sn Oto Durdur
  - Güvenilir Wi-Fi SSID Oto Duraklat
  - Bilgisayar Açılışında Otomatik Başlat
- **AMOLED Arayüz (TR/EN):** Saf `#000000` AMOLED + Açık tema, 5 renk teması, canlı ping sparkline grafiği, çok renkli motor günlüğü, canlı DNS izleyici ve Android ile çevrimdışı QR / JSON senkronizasyonu.

## Linux Kurulum & Çalıştırma

```bash
cd desktop
./build_ciadpi.sh       # Yerel C motorunu derler (gcc gerekir)
./run.sh                # Uygulamayı başlatır (Chrome/Brave/Edge --app penceresinde açılır)
./install_linux.sh      # (İsteğe bağlı) Uygulama menüsüne OpenDPI Desktop kısayolu ekler
```

## Windows Kurulum & Çalıştırma

1. GitHub Actions (`OpenDPI-Desktop-Windows-x64.zip`) paketini indirin **veya** kendi makinenizde MinGW-w64 / Clang ile derleyin:
   ```powershell
   cd desktop
   .\build_windows.ps1
   ```
2. `run_windows.bat` dosyasına çift tıklayın (Python 3 yeterlidir; hiçbir `pip install` gerekmez).
3. İsteğe bağlı olarak tek `.exe` paketi oluşturmak için:
   ```powershell
   .\build_windows.ps1 -PackageExe
   ```
