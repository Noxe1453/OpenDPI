# Değişiklik Günlüğü (Changelog)

## v1.1.0
- **Wi-Fi / Mobil Veri Otomatik Profil Geçişi:** Ev Wi-Fi'si ve mobil veri (4.5G/5G) için ayrı DPI profilleri tanımlama ve ağ değiştiğinde kesintisiz otomatik geçiş + DoH HTTP/2 bağlantı tazeleme.
- **Canlı Erişim & Ping Testi:** Ana ekrandan Discord, Roblox, YouTube, Wikipedia, Cloudflare ve özel girilen siteleri aktif OpenDPI tüneli üzerinden gerçek zamanlı ms ölçümüyle test etme.
- **Özel DoH Sunucusu & En Hızlı DNS Testi:** NextDNS / ControlD / Mullvad gibi özel HTTPS DNS URL desteği ve tek tuşla tüm DoH sağlayıcılarının ms karşılaştırması.
- **Pil Optimizasyonu Koruması & Watchdog:** MIUI / OneUI gibi sistemlerin arka planda bağlantıyı kesmemesi için tek tıkla pil istisnası yönlendirmesi ve otomatik motor kurtarma.
- **Gelişmiş Uygulama Seçici (Split Tunneling):** Gerçek uygulama ikonları, tüm yüklü uygulamalar, sistem uygulaması filtresi ve tek tıkla `+ Discord/Roblox` seçimi.
- **Yapılandırma Paylaşımı (JSON İçe / Dışa Aktar):** Çalışan profil ve DNS yapılandırmasını panoya kopyalama / yapıştırma.
- **GitHub Actions CI:** Otomatik test ve APK derleme iş akışı.

## v1.0.0
- İlk sürüm: Native `hev-socks5-tunnel` + `byedpi` (`ciadpi`) DPI bypass motorları, 1 ms düşük gecikmeli split, yerel önbellekli DoH sunucusu, hazır İSS profilleri, otomatik profil bulucu ve Quick Settings Tile.
