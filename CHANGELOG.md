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
