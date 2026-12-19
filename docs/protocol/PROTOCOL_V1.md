# AirLink Interoperability Protocol v1

Transport-independent binary framing shared by **AirLink Android** and **AirLink Linux Desktop**.

## Ports & Discovery
- **UDP Discovery Broadcast:** `47589` (`JSON` beacon every ~3s)
- **TCP Transfer Server:** `47590` (fallback ephemeral port advertised in beacon/QR)
- **mDNS / NSD Service Type:** `_airlink._tcp.`
- **BLE Service UUID:** `6e400001-b5a3-f393-e0a9-e50e24dcca9e`
- **Bluetooth RFCOMM UUID:** `a92a1e40-8b2c-4f9e-9e6a-1f4b7c2d8e01`

## Binary Frame Layout
Every frame on TCP or RFCOMM uses big-endian framing:
- `1 byte` : Frame type (`0x01` = `CONTROL_JSON`, `0x02` = `DATA_CHUNK`, `0x03` = `ENCRYPTED_FRAME`)
- `4 bytes`: Payload length (`0 <= len <= 4,194,304` — strict 4 MB cap)
- `N bytes`: Payload bytes

## Handshake & Encryption
1. Sender sends `HELLO` (`CONTROL_JSON`, unencrypted) with `v=1`, `id`, `name`, `plat`, `enc`, `pub` (Base64 X.509 EC P-256 public key).
2. Receiver replies `HELLO_ACK` with its own `pub` and negotiated `enc`.
3. Both derive identical 256-bit AES-GCM keys via **ECDH P-256 → HKDF-SHA256** and display a 6-digit SAS verification code.
4. All subsequent frames wrap inner `(1-byte innerType || payload)` inside `ENCRYPTED_FRAME`:
   - `12-byte` random IV + `8-byte` monotonic sequence counter + `AES-256-GCM` ciphertext+tag (AAD binds counter + version).
   - Receiver strictly enforces `seq > lastSeq` (replay rejection).

## Transfer Flow
1. Sender sends `TRANSFER_OFFER` (`tid`, `transport`, `totalBytes`, `files[]`).
2. Receiver checks free storage (`StatFs` / `File.usableSpace`), requests explicit user approval (unless `autoReceive`), and replies `TRANSFER_ACCEPT` or `TRANSFER_REJECT`.
3. Per file:
   - `FILE_START` (`id`, `name`, `size`, `mime`, optional `relPath` sanitized against traversal).
   - Streamed `DATA_CHUNK` frames (`256 KB` recommended buffer, `1 MB` TCP windows, deferred flush).
   - `FILE_COMPLETE` (`id`, `size`, `sha256` computed in a single streaming pass during send).
   - Receiver verifies `sha256` (constant-time compare against `FILE_COMPLETE.sha256` or legacy `TRANSFER_OFFER.sha256`), writes atomically from temp `.part` file into `Downloads/AirLink/<relPath>`, and sends `FILE_ACK` (`id`, `verified`, `sha256`).
4. Sender finishes with `TRANSFER_DONE`.

## Split APK Bundle Format (`.apks`)
Exported App Bundles use `airlink-apks-v1` ZIP archives containing:
- `base.apk`
- All readable `split_*.apk` files
- `manifest.json` (`packageName`, `appName`, `versionName`, `versionCode`, `signingCertSha256`, `splitCount`, `apks[]` with per-split SHA-256 checksums)
