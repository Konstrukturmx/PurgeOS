# Security Policy

## Reporting a Vulnerability

If you discover a security vulnerability in PurgeOS (for example, unsafe JSON parsing, unintended command injection in generated shell scripts, or unsafe permission handling), please report it responsibly via the repository maintainer at [https://github.com/Konstrukturmx](https://github.com/Konstrukturmx).

Please **do not** disclose unpatched vulnerabilities in public issue threads until a fix is available.

## Design Commitments

- **No Automatic Silent Execution**: PurgeOS never runs privileged `pm uninstall`, `su`, or `rish` commands silently in the background.
- **Shell Escaping**: Generated ADB, Shizuku, and Root scripts validate and quote package identifiers to reduce injection risk.
- **Local-First Architecture**: All snapshots, audit logs, presets, and cached UAD-ng rules stay strictly on-device.
- **Zero Telemetry**: PurgeOS makes zero outbound network calls except when the user explicitly taps **Sync UAD-ng Catalog**.
