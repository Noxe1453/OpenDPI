# Changelog

## v1.0.0

### Ağ & Performans Motoru
- **Zero-Hop Direct UDP Fast-Path (`hev-direct-udp.c`):** Oyun, ses ve HTTP/3 QUIC trafiği için SOCKS5/loopback baypası, gerçek Full-Cone NAT (`sendto`/`recvfrom`) ve DSCP EF (`0xB8`) Wi-Fi WMM oyun önceliği.
- **Native C ByeDPI (`ciadpi` v17.3) + `hev-socks5-tunnel` (lwIP):** `arm64-v8a`, `armeabi-v7a`, `x86_64`, 16 KB page-size uyumlu, `-10` yüksek iş parçacığı önceliği, `1420` MTU ve düşük jitter `TUN_READ_BATCH = 8`.
- **Optimize DoH DNS Sunucusu:** `1.1.1.1` İstanbul Edge varsayılanı, `110 ms` Hedged Dual-Race yedekleme, Singleflight tekilleştirme, 4096 girdili SWR bellek önbelleği, açılış ön-ısıtması ve `<0.1 ms` yerel reklam/izleyici engelleyici.
- **5 Sadeleştirilmiş DPI Profili + Özel Profil Parametre Oluşturucu:** Tüm profiller TikTok/Instagram uyumlu TCP SNI bölme (`-s 1+s`) ile başlar; Instagram, TikTok, YouTube medya CDN'leri ve e-Devlet varsayılan muafiyet listesinde yer alır.

### Arayüz & Ergonomi
- **Tam `#000000` AMOLED + 5 Renk Paleti** (*Zümrüt, Kobalt, Mor, Kehribar, Titanyum*) ve kalibre edilmiş **Stealth Delta** Adaptive Launcher ikonu.
- **Tek El Ergonomisi:** Sekmeler arası kaydırma (`HorizontalPager`), Android geri tuşuyla ana ekrana dönüş, ana ekrandan Profil/DNS bottom sheet'leri, **Standart / Oyun / Reklamsız** tek tık modları, akordeon Ayarlar ve aranabilir Split Tunnel uygulama seçici.
- **Canlı Telemetri & Tanılama:** Canlı ping rozeti, uygulama içi GPU önbellekli AMOLED Ping/Hız grafiği, Önce/Sonra erişim testi, canlı DNS monitörü (tek tık Engelle/Muafiyet) ve aranabilir renkli Motor Günlüğü.

### Otomasyon & Sistem Entegrasyonu
- **Akıllı Uygulama Tetikleyici (`UsageStatsManager`):** Seçili uygulama (Roblox/Discord) açılınca otomatik başlatma ve isteğe bağlı çıkınca durdurma.
- **Güvenilir Wi-Fi (Oto Duraklat):** Ek arka plan servisi olmadan `NetworkCallback` üzerinden seçili Wi-Fi ağlarında otomatik duraklatma.
- **Sistem Kısayolları:** Çevrimdışı QR & JSON ayar paylaşımı, statik Android App Shortcuts, isteğe bağlı Stealth Delta AMOLED Widget, Quick Settings Tile, Doze/ekran uyanışı soket tazeleme ve Always-On VPN kısayolu.

### Masaüstü Sürümü (Linux & Windows)
- **Android v1.0.0 ile Birebir Özellik Eşitliği:** Harici `pip` paketi gerektirmeyen saf Python 3 standart kütüphanesi + yerel C `ciadpi` motoru.
- **Root/Admin Gerektirmeyen Şifreli DNS (`OPENDPI_DOH_PORT`):** `byedpi/proxy.c` içine eklenen çapraz platform (Linux/Windows Winsock2) yerel DoH kancası ile İSS DNS zehirlemesi sıfır yetkiyle aşılır; 100+ kurallı `<0.1 ms` yerel Reklam Engelleyici ve Canlı DNS Monitörü dahil.
- **4 Sekmeli AMOLED Masaüstü Arayüzü (TR/EN):** 5 AMOLED renk teması, canlı ping sparkline, 1-tık Hızlı Modlar, Otomatik Ağ/DNS Testi, Önce/Sonra karşılaştırması, Özel Profil Parametre Oluşturucu, çok renkli aranabilir Motor Günlüğü ve Android ile QR/JSON ayar senkronizasyonu.
- **Çapraz Platform Otomasyon & CI:** Linux (GNOME/KDE) ve Windows (WinINet) otomatik Sistem Proxy + eski ayar yedeği, Başlangıçta Otomatik Başlatma, Uygulama Tetikleyici, Güvenilir Wi-Fi Oto Duraklatma ve Linux/Windows x64 GitHub Actions derleme hattı.
