# Contributing to AirLink

Thanks for helping make offline sharing better for everyone. This project values working code, honest status notes, and security-conscious changes over flashy UI alone.

## Ground rules

- No account, cloud, or analytics dependencies. AirLink stays offline-first.
- Encryption and integrity checks are not optional. Never weaken ECDH/AES-GCM/SHA-256 flows.
- Never claim a feature is shipped unless it is implemented in source and verified. Update the docs when status changes.
- Keep protocol changes versioned — see [PROTOCOL_V1.md](docs/protocol/PROTOCOL_V1.md).

## Development setup

- Android: Android Studio / Gradle JDK 17+, `./gradlew :app:assembleDebug`
- Linux: `sudo apt install default-jdk kotlin`, then `bash linux-desktop/build-deb.sh`

## Pull requests

1. Fork and create a focused branch (`fix/...`, `feat/...`, `docs/...`).
2. Describe what changed, how you tested it (device/OS), and any remaining limitations.
3. Keep diffs small; separate protocol, Android, and Linux packaging changes.
4. Update README / docs when behavior or download instructions change.

## Reporting bugs

Open a GitHub issue with: device + OS version, AirLink version, transport used (Wi-Fi Direct / LAN / Bluetooth / Web Share), steps to reproduce, expected vs actual, and logs if available. Never paste private keys, tokens, or personal files.

## Code of conduct

By participating you agree to the [Code of Conduct](CODE_OF_CONDUCT.md). Be respectful, constructive, and assume good intent.
