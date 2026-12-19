# AirLink for Windows

The AirLink desktop companion is the same encrypted Kotlin/JVM app on Linux and Windows. It opens a graphical window — no terminal required.

## Option A — portable (fastest)

Requires **Java 17 or newer** on Windows ([Adoptium](https://adoptium.net/)).

1. Copy `linux-desktop/dist/airlink-desktop.jar` next to `windows/AirLink.bat`.
2. Double-click `AirLink.bat`.
3. Allow the Windows Firewall prompt on private networks, or run `allow-firewall.ps1` as Administrator.

For the classic terminal UI, run `AirLink.bat --cli`.

## Option B — real Windows installer (.exe / .msi)

Requires JDK 17+ with `jpackage` (included in full JDKs, not in JRE).

```powershell
cd windows
.\build-windows.ps1          # builds dist\AirLink.exe
.\build-windows.ps1 -Msi     # also builds dist\AirLink.msi
```

The scripts create a Start Menu shortcut and desktop shortcut. Run `dist\AirLink.exe` to launch the GUI.

## Firewall (Administrator PowerShell)

```powershell
.\allow-firewall.ps1
```

This opens:

- `47589/udp` — LAN discovery
- `47590/tcp` — encrypted transfers

AirLink stays fully local — no account, cloud, or internet connection needed.

## Notes

- Received files go to `%USERPROFILE%\Downloads\AirLink`.
- Beacons identify the device as `WINDOWS`, so Android peers show the correct platform.
- Drag files from File Explorer onto a device in the list to send them.
