# PurgeOS

[![License: MIT](https://img.shields.io/badge/License-MIT-00D4AA.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-38BDF8.svg)](https://developer.android.com)
[![FOSS](https://img.shields.io/badge/Telemetry-Zero-00D4AA.svg)](SECURITY.md)

**PurgeOS** is a fully open-source, zero-telemetry Android debloater and package risk inspector built with Kotlin and Jetpack Compose. It pairs live **Universal Android Debloater Next Generation (UAD-ng)** community rules with manifest-derived battery, wake-lock, and tracker risk scoring, reversible ROM snapshots, and multi-method execution workflows.

## Key Features

- **Live UAD-ng Catalog Sync & Offline Import**: Fetch the latest upstream `uad_lists.json` directly over HTTPS (using standard `HttpURLConnection`, zero third-party networking SDKs) or import a local JSON file completely offline. Full `dependencies` and `neededBy` trees are cached locally in Room.
- **Battery, Wake-Lock & Tracker Risk Scoring (0–100)**: Transparent, explainable local analysis inspecting `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, battery-optimization exemptions, background location, foreground services, 45+ known ad/analytics SDK signatures, and optional 30-day dormancy telemetry.
- **Unified Multi-Method Execution Engine**:
  - **On-Device Guided Queue** (zero-PC, standard Android uninstall & App Info intents)
  - **USB / Wireless ADB** (copyable commands and `.sh`, `.bat`, `.ps1` batch scripts)
  - **Shizuku (`rish`)** (non-root shell execution script presets)
  - **Root (`su -c`)** (direct rooted shell scripts)
- **Interactive Wireless ADB Pairing Helper**: Auto-detects local Wi-Fi IPv4 address, provides a shortcut to Developer Options, and builds ready-to-copy `adb pair` / `adb connect` commands.
- **Snapshot Before-and-After Diffs**: Capture rich ROM snapshots and compare any two snapshots—or a snapshot against your live device—broken down into **Removed**, **Disabled**, **Re-enabled**, and **Newly Installed**.
- **Full Disabled-State Backup & Restore**: Export portable `.json` archives of every disabled package and diff/restore them across resets or devices using Android's zero-permission Storage Access Framework.
- **Zero-Telemetry Privacy**: No analytics, no ads, no cloud accounts, and `dependenciesInfo.includeInApk = false` for F-Droid reproducibility.

## Permissions

PurgeOS uses minimal, transparent permissions:

| Permission | Type | Purpose |
| :--- | :--- | :--- |
| `QUERY_ALL_PACKAGES` | Install-time | Inspect installed system/user packages, permissions, and components |
| `REQUEST_DELETE_PACKAGES` | Install-time | Launch system uninstall dialogs for user-selected packages |
| `PACKAGE_USAGE_STATS` | Optional (Special) | Enable 30-day dormant app detection via Usage Access |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Install-time | Optional user-triggered UAD-ng catalog sync & local Wi-Fi IP readout |

Zero accessibility services, zero APK installers, zero storage permissions, and zero background trackers are used.

## Building from Source

```bash
git clone https://github.com/Konstrukturmx/PurgeOS.git
cd PurgeOS
./gradlew :app:assembleDebug
```

## Contributing & Credits

- See [CONTRIBUTING.md](CONTRIBUTING.md), [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md), and [SECURITY.md](SECURITY.md).
- Community package safety ratings originate from **Universal Android Debloater Next Generation (UAD-ng)**.

## License

Released under the [MIT License](LICENSE).  
Copyright (c) 2026 [https://github.com/Konstrukturmx](https://github.com/Konstrukturmx)
