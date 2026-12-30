#!/usr/bin/env bash
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(dirname "$DIR")"
PKG_NAME="opendpi"
VERSION="1.0.0"
ARCH="$(dpkg --print-architecture 2>/dev/null || echo amd64)"
STAGE="$(mktemp -d)"
chmod 755 "$STAGE"
OUT_DEB="$ROOT/OpenDPI-${VERSION}-${ARCH}.deb"

trap 'rm -rf "$STAGE"' EXIT

# Ensure native ciadpi binary is freshly compiled
"$DIR/build_ciadpi.sh"

install -d "$STAGE/DEBIAN"
install -d "$STAGE/opt/opendpi/bin"
install -d "$STAGE/opt/opendpi/ui"
install -d "$STAGE/opt/opendpi/assets"
install -d "$STAGE/usr/bin"
install -d "$STAGE/usr/share/applications"
install -d "$STAGE/usr/share/icons/hicolor/48x48/apps"
install -d "$STAGE/usr/share/icons/hicolor/192x192/apps"

install -m 755 "$DIR/bin/ciadpi" "$STAGE/opt/opendpi/bin/ciadpi"
install -m 755 "$DIR/opendpi_desktop.py" "$STAGE/opt/opendpi/opendpi_desktop.py"
install -m 755 "$DIR/ui_window.py" "$STAGE/opt/opendpi/ui_window.py"
install -m 644 "$DIR/doh_server.py" "$STAGE/opt/opendpi/doh_server.py"
install -m 644 "$DIR/os_integration.py" "$STAGE/opt/opendpi/os_integration.py"
install -m 644 "$DIR/tray_icon.py" "$STAGE/opt/opendpi/tray_icon.py"
install -m 644 "$DIR/ui/index.html" "$STAGE/opt/opendpi/ui/index.html"
install -m 644 "$DIR/assets/opendpi_icon.png" "$STAGE/opt/opendpi/assets/opendpi_icon.png"
install -m 644 "$DIR/assets/opendpi_tray_32.argb" "$STAGE/opt/opendpi/assets/opendpi_tray_32.argb"

# Icons in standard XDG hicolor theme
install -m 644 "$DIR/assets/opendpi_icon.png" "$STAGE/usr/share/icons/hicolor/48x48/apps/opendpi.png"
install -m 644 "$DIR/assets/opendpi_icon.png" "$STAGE/usr/share/icons/hicolor/192x192/apps/opendpi.png"

# System launcher
cat > "$STAGE/usr/bin/opendpi" <<'EOF'
#!/usr/bin/env bash
exec python3 -O /opt/opendpi/opendpi_desktop.py "$@"
EOF
chmod 755 "$STAGE/usr/bin/opendpi"

# Desktop entry (shows OpenDPI with Stealth Delta icon in app menu & taskbar)
cat > "$STAGE/usr/share/applications/opendpi.desktop" <<'EOF'
[Desktop Entry]
Type=Application
Name=OpenDPI
GenericName=DPI Bypass
Comment=Zero-speed-loss Local DPI & Encrypted DoH Bypass
Exec=/usr/bin/opendpi
Icon=opendpi
Terminal=false
Categories=Network;Utility;
StartupNotify=true
StartupWMClass=OpenDPI
EOF
chmod 644 "$STAGE/usr/share/applications/opendpi.desktop"

cat > "$STAGE/DEBIAN/control" <<EOF
Package: ${PKG_NAME}
Version: ${VERSION}
Section: net
Priority: optional
Architecture: ${ARCH}
Maintainer: OpenDPI <dev@opendpi.local>
Depends: python3, python3-gi, gir1.2-gtk-3.0, gir1.2-webkit2-4.1, curl
Description: OpenDPI Desktop - Zero-speed-loss local DPI & DoH bypass
 Open-source, no-root local DPI fragmentation (ByeDPI/ciadpi), encrypted DoH DNS,
 local DNS AdBlocker, optional LAN proxy sharing, jitter monitor, and AMOLED UI.
EOF

dpkg-deb --build --root-owner-group "$STAGE" "$OUT_DEB"
echo "Built $OUT_DEB ($(du -h "$OUT_DEB" | cut -f1))"
