# AirLink Feature Gap Analysis & Security Comparison

## Gap Analysis vs. Top Competitors
| Capability | Status in AirLink | Notes |
|---|---|---|
| Offline encrypted file transfer (Android) | Implemented (compiled & JVM-tested) | Needs 2-device RF benchmark |
| Zero-permission Photo/Video/Audio/Doc pickers | Implemented | Uses `PickVisualMedia` & SAF |
| Recursive folder sharing (nested relative paths) | Implemented in this upgrade | Fixes tree URI stream bug |
| Split APK `.apks` bundle export + manifest | Implemented in this upgrade | Streams `base.apk` + `split_*.apk` + `manifest.json` + SHA-256 |
| Multi-device simultaneous send queue | Implemented in this upgrade | Independent per-peer transfer status tracking |
| User-initiated Clipboard / Note / URL sharing | Implemented in this upgrade | Never scrapes clipboard silently in background |
| Browser Web Share (Windows/macOS/Linux/iOS) | Implemented | 128-bit random token, constant-time check |
| Native Linux Mint desktop companion | Source module added (`linux-desktop/`) | Requires execution/packaging on real Linux Mint host |
| Optional bidirectional folder sync & remote browse | Roadmap / Spec documented | Intentionally not faked or stubbed with mock UI |

## Security Controls Comparison
- **Key Exchange:** Ephemeral ECDH P-256 (`secp256r1`)
- **Key Derivation:** HKDF-SHA256 with session-unique keys
- **Frame Encryption:** AES-256-GCM with random 12-byte IV + monotonic 8-byte sequence counter (replay protection)
- **QR Pairing:** Signed ephemeral payload, 5-minute TTL, self-scan rejection
- **File Safety:** Strict basename sanitization, relative-path traversal blocker (`..` and absolute paths stripped), `StatFs` storage check, temp `.part` cleanup, never auto-executes received files
- **Web Share:** Per-session 96-bit/128-bit random token, `X-Content-Type-Options: nosniff`, `Cache-Control: no-store`, CRLF MIME header sanitization
