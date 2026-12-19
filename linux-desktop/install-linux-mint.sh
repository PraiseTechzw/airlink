#!/usr/bin/env bash
set -euo pipefail

# One-command installer for Linux Mint, Ubuntu, and Debian.
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEB="$SCRIPT_DIR/dist/airlink-desktop_1.0.0_all.deb"

if [[ ! -f "$DEB" ]]; then
  echo "Prebuilt .deb not found — building it now..."
  bash "$SCRIPT_DIR/build-deb.sh"
fi

echo "Installing AirLink Desktop..."
sudo apt install -y "$DEB"

if command -v ufw >/dev/null 2>&1; then
  echo "Opening AirLink LAN ports in UFW firewall..."
  sudo ufw allow 47589/udp comment "AirLink Discovery" || true
  sudo ufw allow 47590/tcp comment "AirLink Transfer" || true
fi

echo "Done! Launch with: airlink-desktop"
