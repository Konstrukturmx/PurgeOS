# Contributing to PurgeOS

Thank you for helping make Android cleaner, faster, and more transparent!

## Code of Conduct

All contributors are expected to follow our [Code of Conduct](CODE_OF_CONDUCT.md).

## How You Can Contribute

1. **Report bugs** using the bug report template in `.github/ISSUE_TEMPLATE/bug_report.md`.
2. **Suggest features or risk signatures** (e.g., new tracker SDK prefixes or ROM compatibility notes).
3. **Improve UAD-ng compatibility** or add unit tests under `app/src/test/`.
4. **Update documentation & translations**.

## Development Rules

- **Zero Closed-Source Blobs**: Do not add proprietary SDKs, ad libraries, or telemetry frameworks.
- **Play & F-Droid Hygiene**: Keep permissions minimal. Never introduce `BIND_ACCESSIBILITY_SERVICE`, `REQUEST_INSTALL_PACKAGES`, or broad storage permissions.
- **License Compatibility**: Contributions are accepted under the [MIT License](LICENSE).
- **Code Style**: Standard Kotlin formatting, Jetpack Compose Material 3 tokens from `Theme.kt`, and no hardcoded hex colors inside composables.

## Pull Request Checklist

- [ ] `./gradlew :app:assembleDebug` builds cleanly.
- [ ] New UI controls include `Modifier.testTag(...)` and accessible `contentDescription`.
- [ ] Strings added to `res/values/strings.xml` where appropriate.
- [ ] No extraneous dependencies or binary blobs committed.
