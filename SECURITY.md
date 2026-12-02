# Security Policy

## Supported Versions
Security fixes are prioritized for the latest maintained release on the primary branch. Support for older APKs or unmaintained tags is not guaranteed; update to the latest maintained version unless maintainers explicitly announce otherwise.

| Version | Security support |
|---|---|
| Latest maintained release | Security fixes prioritized |
| Older releases | Not guaranteed |

Repository release notes and announcements are the source of truth for current maintenance status.

## Reporting a Vulnerability
**Do not report vulnerabilities through public issues, discussions, pull requests, or comments.**

Use GitHub **Private Vulnerability Reporting** for this repository (`https://github.com/JorgeGBeltre/Wandroid---Android-Wallet-Client/security/advisories/new`), if enabled, or create a private GitHub Security Advisory and request maintainer collaboration. If private reporting is unavailable, contact a maintainer through a private channel listed by the repository. Do not send sensitive details through public channels.

Include, where safely possible:
- Vulnerability description and affected version, commit, Activity/Fragment, or component.
- Android OS version, device/emulator configuration, and build variant (`debug` vs `release`).
- Reproduction steps or a minimal proof of concept using synthetic sandbox accounts.
- Expected and actual security impact.
- Redacted Logcat excerpts or network traces with tokens, keys, and personal data removed.
- Any known workaround or mitigation.

Allow maintainers a reasonable opportunity to investigate and prepare a fix before public disclosure. Do not access, modify, or retain third-party accounts, devices, or funds during research.

## Sensitive Data: Never Publish
Never attach or commit Android release keystores (`.jks`, `.keystore`), keystore passwords, production API keys, live Stripe/PayPal/Firebase secrets, BIP-39 recovery phrases, private keys, JWT access/refresh tokens, raw PAN/CVV card data, real NFC/EMV card dumps, JVM/Android heap dumps (`*.hprof`), SQLite Room database files from real accounts, or unredacted Logcat captures. Use synthetic data, sandbox endpoints, and redacted logs.

## Security-Critical Areas
Reports are especially relevant to:
- Hardware-backed credential storage (`EncryptedSharedPreferences` / Android Keystore), salted `PBKDF2` passcode hashing, biometric unlock (`BiometricAuthManager`), and background `AppLockManager` enforcement.
- Multi-factor BIP-39 recovery phrase reveal (`RecoveryPhraseActivity`), TOTP 2FA secret handling (`TwoFactorAuthActivity`), `FLAG_SECURE` screen protection, clipboard sensitivity flags, and lifecycle secret clearing.
- OkHttp `AuthInterceptor` and `TokenAuthenticator` bearer attachment, synchronous token refresh, public-route isolation, and Logcat header/body redaction.
- Local data isolation and complete cleanup (`WalletDatabase`, `TokenManager`, WebView `CookieManager` / `WebStorage`) across logout, session expiration, password change, and in-app account deletion.
- Deep-link verification (`wandroid://paypal/*` order token matching) and WebView origin/JavaScript bridge restrictions (`SwappedActivity` HTTPS `*.swapped.com` allowlist).
- Contactless NFC/EMV ISO-DEP card reading, CameraX OCR card scanning, and direct client-side Stripe payment method tokenization.
- Exported components, `AndroidManifest.xml` intent filters, `network_security_config.xml` cleartext/TLS enforcement, and R8 obfuscation/keep boundaries.
- Debug-only surfaces (`DeveloperSettingsActivity` / `BuildConfig.DEBUG` guards) and third-party Gradle dependency vulnerabilities.

This list is not exhaustive and does not assert that every control is present in every release. Report observed behavior and affected versions.

## What to Expect
Maintainers will make reasonable efforts to acknowledge reports privately, assess severity and reproducibility, coordinate investigation, prepare and test a fix or mitigation, and publish an advisory and corrected release when appropriate. Response times depend on severity, complexity, dependencies, and maintainer availability. This policy makes no fixed response-time guarantee.

## Coordinated Disclosure
Do not publicly disclose an unpatched vulnerability or exploit details before coordinating with maintainers. Once a fix or mitigation is available, maintainers may publish an advisory describing impact, affected versions, remediation, and upgrade steps.

## Scope and Good-Faith Research
This policy covers `Wandroid---Android-Wallet-Client` and its maintained Android build artifacts. Vulnerabilities in the Android OS, Google Play Services, Firebase, Stripe/PayPal/Swapped web hosts, or backend infrastructure (`Wallet-Api`) should be reported to the corresponding repository or vendor; privately explain any client-specific impact to this project's maintainers.

Testing must be authorized, non-destructive, confined to sandbox/testnet accounts and devices you own, and limited to systems and data you are explicitly permitted to test.
