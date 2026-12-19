# SHAREit, AirDrop & Quick Share Deep-Dive Analysis

## 1. SHAREit (`shareit-analysis.md` summary)
- **Observed user complaints (Reddit `r/AndroidQuestions`, `r/degoogle`, security reports):**
  - Full-screen ads, lockscreen popups, unsolicited content feeds, and heavy background battery drain.
  - Historical Play Protect warnings and Man-in-the-Disk vulnerabilities allowing arbitrary file/package tampering.
  - Excessive permission harvesting and tracking installed/uninstalled apps to remote servers.
- **AirLink engineering response:**
  - Zero ad SDKs, zero analytics, zero remote servers.
  - Play-policy-compliant `<queries>` (`MAIN` + `LAUNCHER`) without `QUERY_ALL_PACKAGES`.
  - Complete Split APK `.apks` export with SHA-256 verification and explicit user install via Android `PackageInstaller` / system prompt (never auto-executes received files).

## 2. Apple AirDrop (`airdrop-analysis.md` summary)
- **Observed user complaints:**
  - The classic `"Waiting…"` loop when BLE discovery succeeds but AWDL Wi-Fi negotiation hangs.
  - Contact-only visibility inconsistencies and large-batch timeouts mid-transfer.
  - Historical research demonstrating privacy leaks of hashed phone numbers/emails in BLE discovery frames.
- **AirLink engineering response:**
  - Explicit connection lifecycle states (`Discovering` → `Connecting` → `Waiting for approval` → `Transferring` → `Verifying` → `Completed`).
  - Zero phone-number/email hashes broadcast over BLE.
  - Clear failure messages with instant retry or QR fallback when radio handshakes fail.

## 3. Google Quick Share (`quickshare-analysis.md` summary)
- **Observed user complaints (`r/GooglePixel`, `r/S24Ultra`, GitHub `rquickshare`):**
  - Intermittent Windows PC dropouts from firewall/VPN interference.
  - Cross-platform bridge confusion (hidden extension updates, geo-restrictions).
  - No official native Linux desktop client.
- **AirLink engineering response:**
  - First-class native Linux Mint / Ubuntu / Debian companion speaking AirLink Protocol v1.
  - Explicit UFW firewall guidance (`47589/udp`, `47590/tcp`) inside Linux setup docs and diagnostics.
  - Zero Play-Services lock-in — works fully offline on local Wi-Fi, hotspot, or Wi-Fi Direct.
