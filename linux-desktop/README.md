# AirLink Desktop Companion (Linux Mint / Ubuntu / Debian)

A graphical, cross-platform Kotlin/JVM companion that talks directly to AirLink Android over **AirLink Protocol v1** (UDP discovery `47589`, TCP transfer `47590`, ECDH P-256 + HKDF-SHA256 + AES-256-GCM encryption, single-pass SHA-256 verification, and nested folder preservation).

> **Status:** A real installable `.deb` package is included at `dist/airlink-desktop_1.0.0_all.deb`. It opens the GUI by default; `airlink-desktop --cli` still launches the classic terminal interface. The same JAR also runs on Windows — see [`windows/README.md`](../windows/README.md).

## Install (Linux Mint / Ubuntu / Debian)

```bash
sudo apt install ./dist/airlink-desktop_1.0.0_all.deb

# If UFW is enabled, allow AirLink's LAN ports:
sudo ufw allow 47589/udp comment "AirLink LAN Discovery"
sudo ufw allow 47590/tcp comment "AirLink File Transfer"

# Launch from your applications menu, or:
airlink-desktop
```

Or run the all-in-one helper:

```bash
bash install-linux-mint.sh
```

## Graphical interface

- Nearby devices appear automatically — no typing IP addresses.
- **Send files** / **Send folder** buttons, or drag files from your file manager onto a device.
- Live activity log shows incoming, sent, saved, and rejected transfers.
- **Open downloads** jumps to `~/Downloads/AirLink/`.
- Beacon identifies this machine as `LINUX` so Android peers show the right platform.

## Firewall Setup (UFW)

```bash
sudo ufw allow 47589/udp comment "AirLink LAN Discovery"
sudo ufw allow 47590/tcp comment "AirLink File Transfer"
```

## Build from source

Requires JDK 17+, Kotlin compiler, and `dpkg-deb`:

```bash
sudo apt install default-jdk kotlin
bash build-deb.sh
```

The script compiles `AirLinkDesktopCore.kt`, `AirLinkDesktop.kt`, and `AirLinkDesktopGui.kt` into `dist/airlink-desktop.jar`, sets the GUI main class, and builds `dist/airlink-desktop_1.0.0_all.deb`.

To run without installing:

```bash
java -jar dist/airlink-desktop.jar          # GUI
java -cp dist/airlink-desktop.jar AirLinkDesktopKt   # CLI
```

## CLI commands (advanced)

- `peers` — list discovered devices
- `send <peer-index> <file-or-folder-path>` — send a file or folder tree
- `quit` — clean shutdown

Incoming files are saved safely under `~/Downloads/AirLink/` with path-traversal protection and collision renaming (`file (1).ext`). Never auto-executes received files.

## Packaging roadmap

AppImage and Flatpak builds remain on the roadmap. Flatpak manifests must grant `--share=network` and `--filesystem=xdg-download` so LAN discovery and Downloads access are not blocked.
