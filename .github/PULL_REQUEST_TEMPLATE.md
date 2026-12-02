## Summary
<!-- Explain what this pull request changes and why. -->

## Related issue
<!-- Fixes #123, Closes #123, or References #123. -->

## Change type
- [ ] Bug fix
- [ ] New feature
- [ ] Wallet, payment, or backend contract update
- [ ] Security or privacy improvement
- [ ] UI/UX or accessibility improvement
- [ ] Refactoring
- [ ] Documentation
- [ ] Tests, Gradle, or CI tooling
- [ ] Breaking change

## Affected components
- [ ] `domain/` (models, repository interfaces, use cases)
- [ ] `data/` or `network/` (Room database, Retrofit `ApiService`, DTOs, OkHttp interceptors)
- [ ] `presentation/` (Hilt `ViewModel` classes, `LiveData<Resource<T>>`)
- [ ] `ui/auth/` (Onboarding, Login, Register, ConfirmEmail, PhoneAuth, ForgotPassword, BiometricLock)
- [ ] `ui/home/`, `ui/send/`, or Safetix `RET` P2P transfers
- [ ] `ui/cards/` or NFC/EMV & CameraX card scanning / Stripe tokenization
- [ ] `ui/paypal/` or `ui/swapped/` (Custom Tabs, deep links, WebView)
- [ ] `ui/settings/` (Passcode, 2FA TOTP, Recovery Phrase, KYC, Account Deletion)
- [ ] `util/` or `di/` (`TokenManager`, `AppLockManager`, Hilt modules)
- [ ] Gradle build, R8/ProGuard rules, `AndroidManifest.xml`, or documentation
- [ ] Other: <!-- specify -->

## Technical description
<!-- Describe the implementation, Clean Architecture/MVVM flow, and relevant Android lifecycle decisions. -->

## Wallet, payment, and API contract impact
<!-- Identify affected /api/v1/* endpoints, idempotency keys, Room cache behavior, deep links,
or payment tokenization/checkout flows. If not applicable, write "Not applicable". -->

## Security and privacy impact
<!-- Explain changes to EncryptedSharedPreferences, AppLock/Passcode/Biometrics, FLAG_SECURE,
WebView/deep-link validation, Room/WebView cache clearing, or Logcat output. If not applicable, say so. -->

## UI, lifecycle, and Play Store impact
<!-- Describe configuration changes (rotation/process death), Fragment constructors, permissions,
R8 minification rules, or 16 KB page alignment impact. If not applicable, say so. -->

## Testing
Commands executed and results:

```text
# Exact commands and output summary (e.g. ./gradlew testDebugUnitTest assembleDebug assembleRelease)
```

- [ ] JUnit/Mockito regression tests added or updated under `app/src/test/`.
- [ ] New behavior has automated unit tests where applicable.
- [ ] `./gradlew testDebugUnitTest` passes.
- [ ] `./gradlew assembleDebug` and R8 `./gradlew assembleRelease` succeed.
- [ ] Activity/Fragment rotation and process recreation edge cases considered.
- [ ] Physical device or emulator verification performed (specify below if run, or note why not run).

Testing notes:
<!-- Include Android API level, device/emulator details, zipalign 16 KB check if relevant, and limitations. -->

## Compatibility and migration
- [ ] No breaking changes.
- [ ] Breaking changes documented with migration guidance.
- [ ] Room database version/migration handling verified if entities changed.
- [ ] Backend `Wallet-Api` contract compatibility verified.

## Documentation
- [ ] `README.md` updated where necessary.
- [ ] Examples use synthetic data and repository-relative paths.
- [ ] No documentation update required.

## Pull Request Checklist

### Architecture and Android lifecycle
- [ ] Clean Architecture + MVVM boundaries respected (`UI` -> `ViewModel` -> `UseCase` -> `Repository`).
- [ ] Async callbacks check `binding != null && !isFinishing() && !isDestroyed()` before touching UI.
- [ ] All `Fragment` / `DialogFragment` classes preserve a public no-argument constructor.
- [ ] Changes are focused and avoid unrelated refactoring.

### Wallet and payment safety
- [ ] State-changing payment and crypto send calls include and properly rotate `Idempotency-Key` headers.
- [ ] Card tokenization uses direct Stripe tokenization without sending raw PANs to the backend in release builds.
- [ ] Room, `TokenManager`, and WebView storage are cleared cleanly on logout / account deletion.

### Security and release readiness
- [ ] No keystores, `local.properties`, heap dumps (`*.hprof`), live API keys, mnemonics, or tokens committed.
- [ ] Sensitive screens enforce `FLAG_SECURE` and clear secrets on `onStop()`.
- [ ] Logcat interceptors do not log `Authorization` headers or sensitive request/response bodies.
- [ ] `proguard-rules.pro` updated for any new DTOs or `@JavascriptInterface` classes.

### Final review
- [ ] I reviewed my own diff.
- [ ] Temporary, generated, and unrelated files were removed.
- [ ] I followed the Code of Conduct and contribution guidelines.
