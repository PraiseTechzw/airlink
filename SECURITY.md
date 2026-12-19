# Security Policy

## Supported versions

| Version | Supported |
|---|---|
| 1.0.x (current) | ✅ |
| < 1.0 | ❌ |

## Reporting a vulnerability

**Please do not open a public issue for security vulnerabilities.** Contact the repository owner privately through GitHub (Security tab → Report a vulnerability, or direct message) with:

- Affected component (Android app, Linux companion, protocol, Web Share, APK export)
- Version and platform
- Steps to reproduce / proof of concept
- Potential impact

You should receive an acknowledgement within 7 days. We will coordinate disclosure after a fix is available.

## Security design notes

- Ephemeral ECDH P-256 + HKDF-SHA256 + AES-256-GCM with replay protection.
- 6-digit SAS comparison for pairing; QR payloads are signed and expire after 5 minutes.
- Strict filename/path sanitization; received files are never auto-executed.
- Web Share uses per-session random tokens with `no-store` and `nosniff` headers.
- Keep UFW ports `47589/udp` (discovery) and `47590/tcp` (transfer) scoped to trusted LANs where possible.
