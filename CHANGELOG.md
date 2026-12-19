# Changelog

All notable changes to this project are documented here. Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [1.0.0] - 2026-12-19

### Added
- Installable Debian package `linux-desktop/dist/airlink-desktop_1.0.0_all.deb` for Linux Mint, Ubuntu, and Debian with `airlink-desktop` launcher and XDG menu entry.
- One-command Linux installer `linux-desktop/install-linux-mint.sh` that opens UFW ports `47589/udp` and `47590/tcp`.
- **Invite & Install AirLink Fast** flow in **Share Across Devices** and **Settings** — local Wi-Fi QR code and Android Share Sheet APK distribution for offline friend invites.
- AirLink Protocol v1: real TCP/UDP LAN & Wi-Fi Direct transfer, Bluetooth RFCOMM, BLE discovery, browser Web Share, ECDH P-256 + AES-256-GCM encryption, SHA-256 streaming verification, nested folder preservation, split-APK `.apks` export.
- Cross-platform Kotlin/JVM desktop companion with a graphical interface (`linux-desktop/AirLinkDesktopGui.kt`) and shared protocol engine (`AirLinkDesktopCore.kt`) — auto-discovery, send files/folders, drag-and-drop, activity log, and one-click Downloads folder; CLI remains available with `--cli`.
- Windows desktop support: portable `AirLink.bat` launcher, `jpackage`-based `.exe`/`.msi` build script, and firewall helper for ports `47589/udp` and `47590/tcp`.
- Installable `.deb` now launches the GUI by default with a non-terminal XDG menu entry.
- Project documentation: README, contributing guide, code of conduct, security policy, protocol spec, research, and quality notes.

### Notes
- Desktop package interoperability should be confirmed on physical Linux Mint / Ubuntu / Debian hardware.
- Features listed as roadmap in `docs/research/feature-gap-analysis.md` are not yet shipped.

[1.0.0]: https://github.com/PraiseTechzw/airlink/releases/tag/v1.0.0
