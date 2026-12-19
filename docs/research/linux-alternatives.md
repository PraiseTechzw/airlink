# Linux Alternatives & Ecosystem Audit

Based on GitHub issue trackers and Linux community reports for **LocalSend**, **KDE Connect**, **Syncthing**, and **Warpinator**:

## Key Findings
1. **LocalSend:** Top GitHub issue is devices failing to see each other due to Wi-Fi AP isolation, UFW/firewalld blocking multicast, or VPN/Docker bridges binding the wrong interface. Large batches (5,000+ small files) can freeze Android clients, and custom SAF save folders cause Android 11+ permission errors.
2. **KDE Connect:** Android Doze kills the background listener unless excluded from battery optimization; non-KDE desktops (GNOME/XFCE/Cinnamon/i3) encounter DBus/notification quirks; encryption key mismatches occasionally require unpairing/re-pairing.
3. **Syncthing:** Continuous file watchers drain mobile battery; simultaneous edits generate `.sync-conflict` files; scoped storage restricts arbitrary SD card syncing.
4. **Warpinator (Linux Mint):** Flatpak sandboxing blocks LAN discovery unless host network permissions and firewall ports are configured; Android client discovery feels inconsistent across routers.

## Licensing & Security Comparison Summary
- **LocalSend:** Apache 2.0 / MIT (Flutter + Rust core). Self-signed TLS.
- **KDE Connect:** GPL v2/v3. Paired RSA/TLS certificates.
- **Syncthing:** MPL 2.0. Mutual TLS with device ID fingerprints.
- **Warpinator:** GPL v3. Group-code encrypted gRPC.
- **AirLink (this repo):** Clean-room Kotlin implementation using standard JDK/Android crypto only (`ECDH P-256`, `HKDF-SHA256`, `AES-256-GCM`, monotonic 8-byte replay counter, constant-time token comparison, strict filename & relative-path sanitization). No third-party GPL code copied.
