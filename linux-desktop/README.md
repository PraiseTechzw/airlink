# AirLink Linux Desktop Companion (Linux Mint / Ubuntu / Debian)

Native Kotlin/JVM companion communicating directly with AirLink Android over **AirLink Protocol v1** (UDP discovery `47589`, TCP transfer `47590`, ECDH P-256 + HKDF-SHA256 + AES-256-GCM encryption, single-pass SHA-256 verification, and nested folder preservation).

> **Honest Status Notice:** This module lives inside the Android build repository as genuine interoperable Kotlin/JVM source. It has **not** been executed or packaged into AppImage/Flatpak/DEB on physical Linux Mint hardware inside this cloud Android container. Build and verify on your Linux Mint / Ubuntu / Debian machine using the commands below.

## Firewall Setup (Linux Mint / Ubuntu UFW)
```bash
sudo ufw allow 47589/udp comment "AirLink LAN Discovery"
sudo ufw allow 47590/tcp comment "AirLink File Transfer"
```

## Quick Run on Linux Mint (Requires JDK 17+ and Kotlin compiler)
```bash
sudo apt install default-jdk kotlin
kotlinc AirLinkDesktop.kt -include-runtime -d airlink-desktop.jar
java -jar airlink-desktop.jar
```

Commands inside the companion:
- `peers` — list discovered Android/Linux devices on the local network
- `send <peer-index> <file-or-folder-path>` — send a file or entire folder tree with ECDH P-256 + AES-256-GCM + SHA-256
- `quit` — cleanly stop discovery and transfer server

Incoming files are saved safely under `~/Downloads/AirLink/` with path-traversal protection and collision renaming (`file (1).ext`). Never auto-executes received files.

## XDG Menu Entry & Packaging Roadmap
- Copy `airlink-desktop.desktop` to `~/.local/share/applications/` after placing `airlink-desktop.jar` in `/opt/airlink/`.
- Packaging targets (run on Linux build host):
  - **DEB:** `jpackage --type deb --name AirLink --input . --main-jar airlink-desktop.jar --main-class AirLinkDesktopKt`
  - **AppImage:** wrap the `jpackage --type app-image` directory with `appimagetool`
  - **Flatpak:** grant `--share=network` and `--filesystem=xdg-download` in manifest so sandbox never blocks LAN discovery (avoiding Warpinator's default Flatpak issue)
