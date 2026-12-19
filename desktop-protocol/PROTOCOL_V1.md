# AirLink Interoperability Protocol v1

## Transport Discovery
- **UDP LAN Beacon**: Port `47589` JSON payload identifying `app: "AIRLINK"`, `v: 1`, `id`, `name`, `platform`, `port`, `os`, `p2p`, `ble`, `pub` (X.509 EC P-256 public key).
- **mDNS / DNS-SD**: Service type `_airlink._tcp.` with TXT keys `id`, `name`, `v`.
- **BLE Discovery**: Service UUID `6e400001-b5a3-f393-e0a9-e50e24dcca9e` carrying compact device ID + name in service data.
- **RFCOMM Fallback**: Service UUID `a92a1e40-8b2c-4f9e-9e6a-1f4b7c2d8e01`.

## Frame Format (TCP / RFCOMM)
Every frame consists of:
1. `type` (1 byte): `0x01` = `CONTROL_JSON`, `0x02` = `DATA_CHUNK`, `0x03` = `ENCRYPTED_FRAME`.
2. `length` (4 bytes big-endian unsigned integer, bounded to 4 MB).
3. `payload` (`length` bytes).

## Security & Session Handshake
1. Client sends unencrypted `HELLO` (`CONTROL_JSON`) containing ephemeral EC P-256 public key and `enc` flag.
2. Server responds `HELLO_ACK` with its ephemeral EC P-256 public key.
3. Both peers derive:
   - AES-256-GCM session key via `HKDF-SHA256(ECDH_shared, salt="airlink-v1", info="AIRLINK-AES256-GCM-KEY")`.
   - 6-digit Short Authentication String (SAS) verification code displayed to both users.
4. All subsequent frames use `ENCRYPTED_FRAME`: `innerType (1B) || sequence (8B) || iv (12B) || aesGcmCiphertextAndTag`.
5. Monotonic `sequence` strictly prevents replay or reordering attacks.

## Cross-Platform Status
- **Android ↔ Android**: Native Wi-Fi Direct, Local Network TCP/UDP + mDNS, BLE Discovery, RFCOMM fallback, signed QR pairing.
- **Windows / Linux / macOS / iOS**: Immediately supported via built-in token-authenticated HTTP Web Share server over local Wi-Fi. Native desktop companions can implement this exact v1 specification.
- **Note on Apple AirDrop**: Direct interoperability with Apple's proprietary AWDL/AirDrop stack is restricted on Android; AirLink uses Web Share / Protocol v1 instead.
