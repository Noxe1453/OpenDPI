#!/usr/bin/env bash
set -e
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
chmod +x "$DIR/run.sh" "$DIR/opendpi_desktop.py"

DESKTOP_FILE="$HOME/.local/share/applications/opendpi-desktop.desktop"
mkdir -p "$(dirname "$DESKTOP_FILE")"
cat > "$DESKTOP_FILE" <<EOF
[Desktop Entry]
Type=Application
Name=OpenDPI Desktop
Comment=AMOLED Local DPI Bypass (Zero Speed Loss)
Exec=$DIR/run.sh
Icon=$DIR/assets/opendpi_icon.png
Terminal=false
Categories=Network;Utility;
StartupWMClass=OpenDPI
EOF
chmod +x "$DESKTOP_FILE"
echo "OpenDPI Desktop uygulama menüsüne eklendi: $DESKTOP_FILE"
