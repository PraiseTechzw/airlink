#!/usr/bin/env bash
set -euo pipefail

# Builds a real installable Debian / Ubuntu / Linux Mint package (.deb) for AirLink Desktop.
# The default launcher opens the graphical companion; `airlink-desktop --cli` stays available.
# Usage: ./build-deb.sh [path-to-airlink-desktop.jar]

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DIST_DIR="$SCRIPT_DIR/dist"
PKG_NAME="airlink-desktop"
PKG_VER="1.0.0"
STAGE="$DIST_DIR/${PKG_NAME}_${PKG_VER}_all"

mkdir -p "$DIST_DIR"
rm -rf "$STAGE"

JAR_PATH="${1:-$DIST_DIR/airlink-desktop.jar}"
if [[ ! -f "$JAR_PATH" ]]; then
  if command -v kotlinc >/dev/null 2>&1; then
    echo "Compiling AirLink desktop sources with kotlinc..."
    kotlinc "$SCRIPT_DIR/AirLinkDesktopCore.kt" "$SCRIPT_DIR/AirLinkDesktop.kt" "$SCRIPT_DIR/AirLinkDesktopGui.kt" \
      -include-runtime -d "$JAR_PATH"
    printf 'Main-Class: AirLinkDesktopGuiKt\n' > "$DIST_DIR/manifest.txt"
    jar ufm "$JAR_PATH" "$DIST_DIR/manifest.txt"
    rm -f "$DIST_DIR/manifest.txt"
  else
    echo "ERROR: $JAR_PATH not found and kotlinc is not installed."
    echo "Install Kotlin on Linux Mint with: sudo apt install default-jdk kotlin"
    exit 1
  fi
fi

mkdir -p "$STAGE/DEBIAN" "$STAGE/opt/airlink" "$STAGE/usr/bin" "$STAGE/usr/share/applications"

cp "$JAR_PATH" "$STAGE/opt/airlink/airlink-desktop.jar"

cat > "$STAGE/usr/bin/airlink-desktop" <<'EOF'
#!/usr/bin/env bash
# GUI by default; pass --cli for the classic terminal interface.
if [[ "${1:-}" == "--cli" ]]; then
  shift
  exec java -cp /opt/airlink/airlink-desktop.jar AirLinkDesktopKt "$@"
fi
exec java -jar /opt/airlink/airlink-desktop.jar "$@"
EOF
chmod 0755 "$STAGE/usr/bin/airlink-desktop"

cat > "$STAGE/usr/share/applications/airlink-desktop.desktop" <<'EOF'
[Desktop Entry]
Name=AirLink
Comment=Fast, offline encrypted wireless file and folder sharing
Exec=/usr/bin/airlink-desktop
Icon=network-wireless
Terminal=false
Type=Application
Categories=Network;FileTransfer;Utility;
Keywords=airdrop;share;wireless;android;transfer;
EOF
chmod 0644 "$STAGE/usr/share/applications/airlink-desktop.desktop"

cat > "$STAGE/DEBIAN/control" <<EOF
Package: ${PKG_NAME}
Version: ${PKG_VER}
Section: net
Priority: optional
Architecture: all
Depends: default-jre-headless | java17-runtime-headless | java21-runtime-headless
Maintainer: AirLink Project <noreply@example.com>
Description: AirLink Desktop Companion for Linux Mint, Ubuntu, and Debian
 Fast, offline peer-to-peer wireless file and folder sharing interoperable
 with AirLink Android using ECDH P-256 + AES-256-GCM encryption and SHA-256
 verification over local Wi-Fi or hotspot. Includes a graphical interface.
EOF

cat > "$STAGE/DEBIAN/postinst" <<'EOF'
#!/bin/sh
set -e
echo "AirLink Desktop installed! Launch AirLink from your applications menu."
echo "For the classic terminal UI, run: airlink-desktop --cli"
echo "If UFW firewall is enabled on Linux Mint, allow AirLink LAN ports:"
echo "  sudo ufw allow 47589/udp comment 'AirLink Discovery'"
echo "  sudo ufw allow 47590/tcp comment 'AirLink Transfer'"
exit 0
EOF
chmod 0755 "$STAGE/DEBIAN/postinst"

OUT_DEB="$DIST_DIR/${PKG_NAME}_${PKG_VER}_all.deb"
dpkg-deb --build --root-owner-group "$STAGE" "$OUT_DEB"
echo "Built package: $OUT_DEB"
