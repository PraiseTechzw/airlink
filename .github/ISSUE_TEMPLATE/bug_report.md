---
name: Bug report
about: Report a reproducible AirLink problem
title: "[Bug] "
labels: bug
assignees: ''
---

**AirLink version**
(e.g. 1.0.0, commit hash, or APK build)

**Platform / device**
- Sender: device model, OS version, AirLink version
- Receiver: device model, OS version, AirLink version

**Transport used**
- [ ] Wi-Fi Direct
- [ ] Local Wi-Fi / LAN
- [ ] Bluetooth RFCOMM / BLE
- [ ] Web Share
- [ ] Linux desktop companion (`.deb` / JAR)

**Steps to reproduce**

1.
2.
3.

**Expected behavior**

**Actual behavior**

**Logs / screenshots**
(Do not include private keys, tokens, or personal files.)

**Checklist**
- [ ] Both devices are on protocol v1 / latest release
- [ ] Linux UFW allows `47589/udp` and `47590/tcp` (if applicable)
- [ ] Battery optimization is not killing discovery
