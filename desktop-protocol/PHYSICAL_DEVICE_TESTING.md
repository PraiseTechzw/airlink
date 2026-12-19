# AirLink Physical Two-Device Testing Checklist

> **Note:** Android Emulators cannot faithfully virtualize Bluetooth LE advertising/scanning, Wi-Fi Direct P2P group negotiation, RF signal strength, or real 5 GHz / 6 GHz throughput. Automated unit/Robolectric tests validate protocol framing, cryptography, QR replay protection, and DI test doubles; the checks below must be executed on **two physical Android devices**.

## Prerequisites
- Install the same AirLink debug/release APK on **Device A** and **Device B** (ideally different OEMs / Android API levels).
- Grant Bluetooth, Nearby Wi-Fi Devices, Camera (for QR), and Notifications permissions when prompted.
- Disable Battery Optimization on both devices via **Settings → Battery Optimization** for uninterrupted background transfers.

## 1. Hardware Capability Verification
- [ ] Open **Settings → Hardware Test Lab** on both devices and tap **Run All Real Tests**.
- [ ] Confirm **Android API**, **ECDH P-256**, **AES-256-GCM + Replay Block**, **QR Expiry Guard**, **Streaming SHA-256**, and **Local TCP Loopback** report `Passed`.
- [ ] Verify Wi-Fi bands (2.4 / 5 / 6 GHz), RAM, Battery, and BLE advertiser status accurately match device specs.

## 2. Bluetooth LE Discovery
- [ ] Enable Bluetooth on both devices and keep **Nearby Sharing** ON in AirLink Home.
- [ ] Open **Devices** on Device A; verify Device B appears with real RSSI signal bars.
- [ ] Turn off Bluetooth on Device B; verify honest status update and no phantom/stale device stays connected.

## 3. Wi-Fi Direct & Local Wi-Fi Transfers
- [ ] Connect both devices to the same Wi-Fi router (LAN mode) and send:
  - [ ] 1 small image (< 1 MB) — verify SHA-256 badge & instant preview.
  - [ ] 1 large video (> 100 MB) — verify constant memory usage, real MB/s speed, ETA, and foreground notification.
  - [ ] 5+ mixed files (photo + PDF + audio) — verify queue ordering and per-file completion checks.
- [ ] Disconnect from the router and repeat over **Wi-Fi Direct (P2P)** with no internet access.
- [ ] Toggle Airplane Mode mid-transfer on Device B; confirm graceful failure and partial temp-file cleanup.

## 4. QR Pairing & Security Validation
- [ ] On Device A, tap **QR Pair** and scan from Device B.
- [ ] Confirm both devices display the **exact same 6-digit SAS verification code**.
- [ ] Re-scan the same QR code immediately; confirm replay rejection message.
- [ ] Wait past expiry window and scan; confirm expired QR rejection message.
- [ ] Scan Device A's own QR code; confirm self-scan rejection.

## 5. Real Application Sharing
- [ ] Open **Share Apps** on Device A; verify real launcher icons, app names, versions, sizes, and `Base+N` split-APK labels.
- [ ] Confirm protected/inaccessible apps are marked `Protected` and cannot be queued.
- [ ] Send a standalone exportable APK to Device B; tap open on **Transfer Complete** and confirm Android's user-approved installer launches cleanly.

## 6. Cross-Platform Web Share
- [ ] Select files and open **Web Share**; start the local token-authenticated server.
- [ ] Open the printed URL (or scan QR) from a Windows, Linux, macOS, or iOS browser on the same Wi-Fi.
- [ ] Verify invalid/missing tokens are denied and downloads complete cleanly.
