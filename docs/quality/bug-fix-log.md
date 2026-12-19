# AirLink Bug Fix Log & Known Issues

## Fixed Bugs
| ID | Severity | Area | Root Cause | Fix Applied |
|---|---|---|---|---|
| AL-001 | Critical | `AirLinkRepository.loadInstalledShareableApps` | `PackageManager.MATCH_DEFAULT_ONLY` hid almost all launcher apps on real phones | Switched to `ResolveInfoFlags.of(0L)` / `0` |
| AL-002 | Critical | `AirLinkNavHost` (`OpenDocumentTree`) | Tree URI passed directly to `contentResolver.openInputStream()`, failing folder transfers | Added `resolveFolderTreeFiles()` recursive SAF walker preserving safe `relativePath` |
| AL-003 | High | `AirLinkRepository` / `ApkBundleExporter` | Split APK App Bundles exported only `base.apk`, omitting split APKs | Added real `.apks` ZIP exporter with `manifest.json`, version code, signing cert SHA-256, and per-split SHA-256 |
| AL-004 | High | `FileTransferEngine` | Pre-transfer double-read SHA-256, 64 KB chunks, per-chunk `flush()`, and per-chunk UI updates throttled speed | Upgraded to single-pass SHA-256, 256 KB buffered streams, 1 MB TCP windows, coalesced flush, and 80 ms UI throttling |
| AL-005 | Medium | `WebShareServer` | Unsanitized `Content-Type` header and 64 KB buffer | Added `FormatUtils.sanitizeHeaderValue()` and 256 KB buffered stream |
| AL-006 | Medium | `ConnectionManager` | Settings collector could restart TCP server mid-transfer | Guarded restart while `activeTransfer.status == TransferStatus.ACTIVE` |

## Known Remaining Limitations (Honest Release Status)
- **Physical RF Validation Pending:** Over-the-air Wi-Fi Direct, BLE, mDNS, RFCOMM, and 2-device speed benchmarks require physical Android devices.
- **Linux Mint Packaging Pending:** `linux-desktop/AirLinkDesktop.kt` is provided and protocol-aligned, but DEB/AppImage/Flatpak packaging and GUI Compose Desktop packaging must be executed on a real Linux host.
- **Background Folder Sync / Remote Browse:** Documented in roadmap (`docs/research/feature-gap-analysis.md`); intentionally not faked or stubbed in production UI.
- **Legacy `ui/theme/` Starter Files:** Unused template files left untouched to avoid churn.
