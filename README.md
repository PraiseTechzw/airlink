<div align="center">

<div aria-label="AirLink logo" role="img" style="font-size:64px;line-height:1">📡</div>

# AirLink

**Offline, encrypted, peer-to-peer file & folder sharing — Android ↔ Android, Android ↔ Linux ↔ Windows, no internet required.**

[![Version](https://img.shields.io/badge/version-1.0.0-blue.svg)](https://github.com/PraiseTechzw/airlink/releases/tag/v1.0.0)
[![Platform](https://img.shields.io/badge/platform-Android%20%7C%20Linux%20%7C%20Windows-green.svg)](#downloads)
[![Protocol](https://img.shields.io/badge/protocol-v1-orange.svg)](docs/protocol/PROTOCOL_V1.md)
[![License](https://img.shields.io/badge/license-MIT-purple.svg)](LICENSE)

</div>

---

## Why AirLink?

Commercial file-sharing apps need accounts, cloud servers, or an internet connection. AirLink doesn't. It discovers nearby devices directly over the local network, negotiates a one-time encrypted session, and streams files and entire folder trees at local Wi-Fi speed — with SHA-256 verification on every file.

- **100% offline** — Wi-Fi Direct, local Wi-Fi, Bluetooth RFCOMM, BLE discovery, and browser Web Share. No cloud, no account, no tracking.
- **End-to-end encrypted** — ephemeral ECDH P-256 → HKDF-SHA256 → AES-256-GCM with replay protection and a 6-digit SAS code.
- **Real integrity** — streaming SHA-256 computed in a single pass and verified before a file is finalized.
- **Folders preserved** — recursive relative paths, traversal protection, collision renaming, never auto-executes received files.
- **Invite & install offline** — share your APK via local Wi-Fi QR code or Android's Share Sheet so friends can install AirLink with zero data used.
- **Cross-platform desktop companion** — friendly graphical app for Linux Mint / Ubuntu / Debian and Windows, interoperable with AirLink Android over LAN. No terminal needed.

---

## How it works

```mermaid
flowchart LR
  A[Android device] -->|Wi-Fi Direct / LAN / BLE / Bluetooth| B[Encrypted AirLink v1 session]
  D[Desktop GUI · Linux / Windows] -->|UDP 47589 discovery · TCP 47590 transfer| B
  B --> C[ECDH P-256 → HKDF-SHA256 → AES-256-GCM]
  C --> D[Streaming SHA-256 verification]
  D --> E[Files & folders in Downloads/AirLink]
  A -->|Invite & Install Fast| F[Wi-Fi QR or Android Share Sheet]
  F --> G[Friend installs APK offline]
```

---

## Downloads

| Platform | Download | How to install |
|---|---|---|
| **Android** | [Latest APK from GitHub Releases](https://github.com/PraiseTechzw/airlink/releases/latest) | Enable *Install unknown apps*, open the APK, install. Or use **Invite & Install AirLink Fast** in the app to get it from a nearby friend offline. |
| **Linux Mint / Ubuntu / Debian** | [`airlink-desktop_1.0.0_all.deb`](linux-desktop/dist/airlink-desktop_1.0.0_all.deb) | `sudo apt install ./linux-desktop/dist/airlink-desktop_1.0.0_all.deb` |
| **Linux (any distro, JAR)** | [`airlink-desktop.jar`](linux-desktop/dist/airlink-desktop.jar) | Requires Java 17+: `java -jar airlink-desktop.jar` |
| **Windows (portable)** | [`AirLink.bat`](windows/AirLink.bat) + [`airlink-desktop.jar`](linux-desktop/dist/airlink-desktop.jar) | Requires Java 17+. Double-click `AirLink.bat`. |
| **Windows (installer)** | [`build-windows.ps1`](windows/build-windows.ps1) | On a Windows host with JDK 17+: `.\build-windows.ps1 -Msi` → `windows\dist\AirLink.msi` |

### One-command Linux install

```bash
# Clone or download this repository, then:
sudo apt install ./linux-desktop/dist/airlink-desktop_1.0.0_all.deb

# Allow AirLink's LAN ports through UFW (if enabled):
sudo ufw allow 47589/udp comment "AirLink LAN Discovery"
sudo ufw allow 47590/tcp comment "AirLink File Transfer"

# Launch from terminal or your applications menu:
airlink-desktop
```

The installer also lives at [`linux-desktop/install-linux-mint.sh`](linux-desktop/install-linux-mint.sh) and opens the UFW ports automatically.

### Windows

```powershell
# Portable: copy the JAR next to the launcher, then double-click AirLink.bat
copy linux-desktop\dist\airlink-desktop.jar windows\airlink-desktop.jar

# Real installer (JDK 17+ required):
cd windows
.\build-windows.ps1 -Msi

# Open firewall ports for private networks (Administrator PowerShell):
.\allow-firewall.ps1
```

See [`windows/README.md`](windows/README.md) for the full guide. Received files go to `%USERPROFILE%\Downloads\AirLink`.

---

## Invite & Install offline

Inside the Android app, open **Share Across Devices** or **Settings → Invite Nearby Friends (QR)** and tap **Invite & Install AirLink Fast**.

1. Your device exports its own signed APK (or split-APK `.apks` bundle) locally.
2. Scan the Wi-Fi QR code on a friend's phone — they download the APK over the local network, no mobile data.
3. Or tap **Share** to hand the APK to Android's Share Sheet (Bluetooth, Files, another app).
4. The recipient enables *Install unknown apps* once and installs AirLink.

---

## Desktop companion usage

Launch the GUI from your applications menu (Linux) or Start Menu / `AirLink.bat` (Windows). Nearby devices appear automatically:

1. Select a device.
2. Click **Send files** / **Send folder**, or drag files onto the device.
3. Watch the activity log confirm encrypted, SHA-256-verified delivery.

Advanced terminal mode is still available:

```text
airlink-desktop --cli            # or: java -cp airlink-desktop.jar AirLinkDesktopKt
peers                            # discover nearby devices
send <peer-index> <file-or-dir>  # send one file or a whole folder tree
quit                             # clean shutdown
```

Incoming files land in `Downloads/AirLink/`. See [`linux-desktop/README.md`](linux-desktop/README.md) and [`windows/README.md`](windows/README.md) for details and firewall notes.

---

## Build from source

### Android APK

```bash
bash scripts/generate-debug-keystore.sh   # one-time local debug signing setup
./gradlew :app:assembleDebug              # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease            # requires your upload keystore (see app/build.gradle.kts)
```

### Linux `.deb`

```bash
cd linux-desktop
bash build-deb.sh                 # produces dist/airlink-desktop_1.0.0_all.deb
# or install everything in one shot:
bash install-linux-mint.sh
```

Requires `kotlinc` (`sudo apt install default-jdk kotlin`) and `dpkg-deb`.

### Windows `.exe` / `.msi`

```powershell
cd windows
.\build-windows.ps1 -Msi
```

Requires a full JDK 17+ with `jpackage`. The portable JAR is cross-platform and needs only Java 17+.

---

## Documentation & community

- [AirLink Protocol v1](docs/protocol/PROTOCOL_V1.md) — framing, handshake, encryption, transfer flow, `.apks` format
- [Linux desktop guide](linux-desktop/README.md) · [Windows desktop guide](windows/README.md)
- [Community guide](COMMUNITY.md) · [Contributing](CONTRIBUTING.md) · [Code of Conduct](CODE_OF_CONDUCT.md) · [Security policy](SECURITY.md) · [Changelog](CHANGELOG.md)
- Research: [competitive analysis](docs/research/competitive-analysis.md), [feature gaps](docs/research/feature-gap-analysis.md), [Linux alternatives](docs/research/linux-alternatives.md), [ShareIt analysis](docs/research/shareit-analysis.md)
- Quality: [audit](docs/quality/initial-audit.md), [bug-fix log](docs/quality/bug-fix-log.md)

---

## Honest status

The Android transfer engine, QR pairing, Web Share, APK bundle export, and protocol v1 are implemented in source. The desktop companion is genuine interoperable Kotlin/JVM source with a graphical interface, packaged as a Linux `.deb` and scripted for a Windows `.exe`/`.msi`; interoperability should be confirmed on your physical Linux Mint / Ubuntu / Debian or Windows machine. Features marked *roadmap* in the docs are intentionally not presented as shipped.

**License:** MIT · **Maintainer:** AirLink Project
