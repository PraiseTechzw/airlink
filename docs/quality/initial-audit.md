# AirLink Initial Repository Audit

Audited commit state inside `/app` (`app/src/main/java/com/example`, 47 Kotlin source files).

## Findings
1. **CRITICAL — Folder Sharing Tree URI Bug (`AirLinkNavHost.kt:103`):**
   - `ActivityResultContracts.OpenDocumentTree()` returns a `tree` URI, which cannot be opened directly via `contentResolver.openInputStream(uri)`. Sending a picked folder failed at runtime.
   - **Fix scheduled:** Recursive `DocumentsContract` child document walker preserving `relativePath`.
2. **HIGH — Split APK Bundle Incomplete (`AirLinkRepository.kt`):**
   - Apps distributed as Android App Bundles (`splitSourceDirs` non-empty) only exported `base.apk`, leaving language/ABI/density splits behind.
   - **Fix scheduled:** `ApkBundleExporter` exporting complete `.apks` ZIP bundles with `manifest.json`, per-split SHA-256 checksums, version code, and signing certificate SHA-256 fingerprint.
3. **MEDIUM — Web Share Header & Buffer Hygiene (`WebShareServer.kt`):**
   - `streamFile()` used 64 KB buffer with default 8 KB `BufferedInputStream`, and `Content-Type` header did not strip `\r\n` control characters.
   - **Fix scheduled:** Upgrade to 256 KB buffered stream and sanitize `mimeType` header values.
4. **MEDIUM — Settings Collector Restarting Server Mid-Transfer (`ConnectionManager.kt:146`):**
   - Changing device name/auto-receive/encryption while an active transfer is running immediately restarted `FileTransferEngine.startServer(...)`.
   - **Fix scheduled:** Guard server restart when `activeTransfer.status == TransferStatus.ACTIVE`.
5. **MEDIUM — Legacy Unused Template Files (`ui/theme/`):**
   - `ui/theme/Color.kt`, `Theme.kt`, and `Type.kt` remain from the starter template while all screens use `core/designsystem/`. Flagged as low-risk cleanup (kept untouched to avoid unnecessary churn).
6. **HONEST LIMITATION — No Emulator / Physical Radios in Cloud Container:**
   - BLE, Wi-Fi Direct, mDNS, RFCOMM, and native Linux Mint runtime packaging require physical hardware testing. See `desktop-protocol/PHYSICAL_DEVICE_TESTING.md` and `linux-desktop/README.md`.
7. **BUG — Previously Fixed in Turn 6 (`AirLinkRepository.kt:209`):**
   - `PackageManager.MATCH_DEFAULT_ONLY` hid almost all installed launcher apps. Fixed by passing `ResolveInfoFlags.of(0L)` / `0`.
8. **BUG — Previously Fixed in Turn 6 (`FileTransferEngine.kt`):**
   - Pre-transfer double-read SHA-256, 64 KB chunking, per-chunk `flush()`, and per-chunk Compose `StateFlow` updates replaced with single-pass SHA-256, 256 KB buffered chunks, 1 MB TCP windows, coalesced flushing, and 80 ms UI throttling.
