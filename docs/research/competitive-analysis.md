# AirLink Competitive Analysis

Evidence-based technical and product audit synthesizing public user reports (Reddit `r/Android`, `r/GooglePixel`, `r/S24Ultra`, `r/degoogle`), GitHub issue trackers (LocalSend, rquickshare, TrebleShot, KDE Connect, Syncthing, Warpinator), and official platform documentation.

## Matrix

| Product | Primary Platforms | Discovery | Transport | Encryption | Ads / Account | Biggest Real-World Pain Point |
|---|---|---|---|---|---|---|
| **Apple AirDrop** | iOS, macOS, iPadOS | BLE + AWDL | AWDL peer-to-peer Wi-Fi | TLS | None / Apple ID optional | Endless "Waiting..." loops, channel congestion, BLE contact-hash privacy concerns |
| **Google Quick Share** | Android, Windows, ChromeOS | BLE + mDNS | Wi-Fi Direct / LAN / BT | E2E TLS | None / Google optional | PC dropouts, hidden extension updates for cross-OS bridges, no native Linux client |
| **SHAREit** | Android, iOS, Windows | Hotspot / Wi-Fi Direct | Local HTTP / Socket | Weak historical record | Heavy ads, popups | Malware/Play Protect flags, excessive permissions, bloated feeds, Man-in-the-Disk history |
| **LocalSend** | Android, iOS, Win, Linux, macOS | UDP multicast + HTTP | HTTP/REST over LAN | TLS self-signed | None / No account | AP isolation/UFW discovery failures, crashes on 5,000+ file batches, Android SAF folder issues |
| **KDE Connect** | Linux, Android, Win, macOS | UDP broadcast | TCP + TLS | TLS paired certs | None / No account | Android Doze kills background service, DBus/port quirks on non-KDE desktops, broken re-pairing |
| **Syncthing** | Linux, Android, Win, macOS | Global/Local discovery | TLS/BEP | Mutual TLS | None / No account | Not designed for quick ad-hoc sends, battery drain from watchers, `.sync-conflict` complexity |
| **Warpinator** | Linux Mint, Android | mDNS / Zeroconf | gRPC / TCP | Group-code TLS | None / No account | Flatpak sandbox blocks LAN discovery by default, inconsistent Android client discovery |
| **AirLink (Target)** | **Android + Native Linux** | **BLE + UDP + mDNS + QR** | **Wi-Fi Direct / LAN TCP / RFCOMM** | **ECDH P-256 + HKDF + AES-256-GCM** | **None / No account** | **Requires physical multi-device validation for RF throughput & Linux Mint packaging** |

## Core Requirements Derived for AirLink

1. **Zero ads, zero trackers, zero mandatory accounts** (direct response to SHAREit backlash).
2. **Explicit QR + PIN pairing fallback** when multicast/mDNS/AP-isolation blocks discovery (solves #1 complaint in LocalSend, Warpinator, and Quick Share).
3. **Play-policy-compliant privacy pickers** (`PickVisualMedia`, SAF `OpenDocumentTree` recursive traversal) instead of requesting broad storage permissions (solves LocalSend/Android 11+ issues).
4. **Single-pass streaming + throttled UI updates + 256 KB buffers** (solves progress stalls on large videos & batch freezes).
5. **Complete Split APK `.apks` bundle export with `manifest.json` and SHA-256 checksums** (solves SHAREit/APK extractor failure on modern Android App Bundles).
6. **Genuine Linux Mint / Debian companion** communicating over the exact same AirLink Protocol v1 framing and cryptography.
