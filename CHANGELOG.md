# Changelog

All notable changes to PurgeOS are documented in this file.

## [2.0.0] - 2026-12-19

### Added
- **MIT Open-Source Release**: Licensed under the MIT License (`Copyright (c) 2026 https://github.com/Konstrukturmx`), complete with `README.md`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, GitHub templates, and F-Droid Fastlane metadata.
- **Live UAD-ng Catalog Sync & Offline Import**: Fetch upstream `uad_lists.json` over HTTPS via `HttpURLConnection` or import locally via SAF, persisting full `dependencies` and `neededBy` trees in Room.
- **Battery, Wake-Lock & Tracker Risk Scoring (0–100)**: Inspects manifest permissions, boot-start receivers, battery exemptions, foreground services, background location, and 45+ known ad/analytics SDK signatures.
- **Unified Multi-Method Execution Engine**: Support for **On-Device Guided**, **USB / Wireless ADB**, **Shizuku (`rish`)**, and **Root (`su -c`)** scripts.
- **Wireless ADB Setup & Pairing Helper**: Auto-detects local Wi-Fi IPv4 address and builds copyable `adb pair` and `adb connect` commands with a Developer Options shortcut.
- **Snapshot Before-and-After Diff View**: Rich package-level ROM snapshots with instant diff comparison (`Removed`, `Disabled`, `Re-enabled`, `Newly Installed`) against any snapshot or the live device.
- **Full Disabled-State Backup & Restore**: Portable `.json` export/import of disabled app states with live diff preview and guided restore actions.
- **In-App About & MIT License Screen**: Displays full license text, upstream UAD-ng credit, dependency notices, and zero-telemetry verification.

## [1.0.0] - 2026-12-18

### Added
- Initial PurgeOS release with live package scanning, built-in UAD-style safety catalog, deep package inspector, guided removal queue, ADB script studio (`.sh`, `.bat`, `.ps1`), audit logs, and local snapshots.
