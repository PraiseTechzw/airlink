#!/usr/bin/env bash
set -euo pipefail

# Generates the local debug keystore expected by app/build.gradle.kts.
# The keystore is intentionally gitignored — never commit signing material.

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
KEYSTORE="$ROOT/debug.keystore"

if [[ -f "$KEYSTORE" ]]; then
  echo "Debug keystore already exists: $KEYSTORE"
  exit 0
fi

keytool -genkeypair -v \
  -keystore "$KEYSTORE" \
  -storepass android \
  -keypass android \
  -alias androiddebugkey \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -dname "CN=Android Debug, OU=Android, O=AirLink, L=Harare, ST=Harare, C=ZW"

echo "Created $KEYSTORE (debug-only; do not use for Play Store releases)."
