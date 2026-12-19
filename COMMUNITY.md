# AirLink Community

AirLink is built by people who believe file sharing should work without accounts, cloud servers, or an internet connection. This document explains where to go, how to help, and how to get answers.

## Quick links

| What | Where |
|---|---|
| Download Android APK | [GitHub Releases](https://github.com/PraiseTechzw/airlink/releases/latest) |
| Download Linux `.deb` | [Repository package](linux-desktop/dist/airlink-desktop_1.0.0_all.deb) or the release assets |
| Install on Linux Mint / Ubuntu / Debian | [linux-desktop/README.md](linux-desktop/README.md) |
| Protocol specification | [PROTOCOL_V1.md](docs/protocol/PROTOCOL_V1.md) |
| Report a bug | [GitHub Issues](https://github.com/PraiseTechzw/airlink/issues) |
| Report a security issue | [SECURITY.md](SECURITY.md) |
| Contribute code or docs | [CONTRIBUTING.md](CONTRIBUTING.md) |
| Behavioral expectations | [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) |

## Getting help

Before opening an issue, check:

1. You are on the latest [release](https://github.com/PraiseTechzw/airlink/releases/latest).
2. Both devices run AirLink with compatible versions (both use Protocol v1).
3. On Linux, UFW allows `47589/udp` (discovery) and `47590/tcp` (transfer).
4. Both devices are on the same local Wi-Fi or hotspot, and battery optimization is not killing discovery.

When you open an issue, include device model, OS version, AirLink version, transport used, and steps to reproduce. Never include private keys or personal files.

## Ways to contribute

- Test on real hardware (Android phones, Linux Mint/Ubuntu/Debian desktops) and report results.
- Improve the README, protocol docs, translations, and install guides.
- Review protocol changes for security and backward compatibility.
- Implement roadmap items listed in [feature-gap-analysis.md](docs/research/feature-gap-analysis.md).
- Invite friends offline using **Invite & Install AirLink Fast** — every new user tests the QR/Share-Sheet installer flow.

## Community principles

- Offline-first: no account, cloud, analytics, or tracking.
- Honest status: mark features as implemented, in progress, or roadmap — never fake them.
- Security over convenience: encryption and integrity checks are mandatory.
- Respectful collaboration: follow the [Code of Conduct](CODE_OF_CONDUCT.md).
