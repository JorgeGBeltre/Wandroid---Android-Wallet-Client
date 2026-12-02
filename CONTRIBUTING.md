# Contributing to Wandroid

Thank you for considering a contribution. Wandroid (`Wandroid---Android-Wallet-Client`) is an offline-first Java 17 Android digital wallet client implementing Clean Architecture, MVVM, Hilt Dependency Injection, Room persistence, and Retrofit/OkHttp networking against `WalletApp API`. Contributions must preserve mobile security boundaries, lifecycle safety, offline-first cache hygiene, API compatibility, and R8/Play Store release readiness.

Please read the [Code of Conduct](CODE_OF_CONDUCT.md). For vulnerabilities, do not open a public issue; follow [SECURITY.md](SECURITY.md).

## 1. Ways to Contribute
You can report reproducible defects, propose enhancements, improve documentation, add JUnit/Mockito tests, fix UI or lifecycle defects, or review pull requests.

## 2. Before Contributing
1. Search existing issues and pull requests.
2. Check current documentation (`README.md`), Gradle configuration, and backend contract expectations.
3. Discuss substantial architectural, navigation, or DTO contract changes before implementation.
4. Describe the problem, affected Android version/device, and expected behavior clearly.
5. Never include release signing keystores (`.jks` / `.keystore`), keystore passwords, production `google-services.json` secrets, Stripe live keys, recovery phrases, bearer tokens, raw card numbers, or real user data.

## 3. Architecture and Boundaries
The application (`com.wallet.wandroid`) follows Clean Architecture + MVVM package boundaries:
- **`domain/`:** Pure Java domain models, repository interfaces, and use cases free of UI/framework coupling.
- **`data/` & `network/`:** Room entities/DAOs (`WalletDatabase`), Retrofit `ApiService` + DTOs, OkHttp `AuthInterceptor` / `TokenAuthenticator`, and repository implementations.
- **`presentation/`:** Hilt-injected `ViewModel` classes exposing reactive `LiveData<Resource<T>>` state.
- **`ui/`:** Activities, Fragments, BottomSheets, and Adapters observing `ViewModel` state, enforcing lifecycle safety and screen security (`FLAG_SECURE` where required).
- **`di/`, `core/`, `util/`:** Hilt modules, `Resource<T>` state primitives, `TokenManager` (`EncryptedSharedPreferences`), `AppLockManager`, and biometric helpers.

Rules:
- Keep Views (`Activity` / `Fragment`) focused on rendering state and user interaction; route domain/API workflows through `ViewModel` -> `UseCase` -> `Repository` where established.
- Guard asynchronous callbacks (`Retrofit`, timers, dialogs) against destroyed or detached `Activity`/`Fragment` lifecycles (`binding == null || isFinishing() || isDestroyed()`).
- Provide required public no-argument constructors on `Fragment` and `DialogFragment` subclasses so Android process recreation never crashes.
- Keep R8/ProGuard rules (`app/proguard-rules.pro`) synchronized whenever adding serialized DTOs or `@JavascriptInterface` bridges.
- Preserve 16 KB ELF native library page alignment compatibility (`compileSdk 35` / `targetSdk 35`).

Follow the package layout currently in the repository; do not introduce parallel architectures or unsolicited language migrations without explicit maintainer approval.

## 4. Development Environment
Use JDK 17 (Temurin recommended) and Android SDK 35 as configured in `gradle.properties` and `app/build.gradle`. Configure local endpoints, Stripe publishable test keys, and optional signing properties via environment variables or untracked `local.properties` (`WANDROID_PROD_BASE_URL`, `WANDROID_STRIPE_PUBLISHABLE_KEY`, `WANDROID_KEYSTORE*`). Never commit `local.properties`, `.jks` files, heap dumps (`*.hprof`), or build outputs.

## 5. Coding Standards
- Follow Java 17 and AndroidX conventions used across `app/src/main/java`.
- Use ViewBinding safely; clear Fragment view bindings in `onDestroyView()`.
- Never log HTTP request/response bodies containing passwords, OTPs, mnemonics, card numbers, or `Authorization` headers in Logcat.
- Preserve exact user password input (do not `.trim()` password fields when verifying or submitting credentials).
- Mark sensitive clipboard copies (such as TOTP secrets or recovery material) with `ClipDescription.EXTRA_IS_SENSITIVE` where supported.
- Avoid unrelated formatting changes.

## 6. Wallet, Payment, and Mobile Security Correctness
Changes involving authentication, AppLock, seed phrase export, crypto transfers, Safetix `RET`, cards/NFC, or external checkouts (`Stripe`, `PayPal`, `Swapped`) require particular care:
- Attach and rotate `Idempotency-Key` headers appropriately on state-changing payment and crypto transfer requests.
- Tokenize payment cards directly against Stripe from the client (`AddCardDialogFragment`) rather than sending raw PANs to the backend in production builds.
- Purge `WalletDatabase.clearAllTables()`, `TokenManager`, and WebView `CookieManager` / `WebStorage` on logout, account deletion, and session invalidation so cached data never leaks across accounts.
- Enforce `WindowManager.LayoutParams.FLAG_SECURE` and `onStop()` memory clearing on screens displaying recovery phrases or TOTP secrets.
- Validate deep links and WebView origins strictly (`PayPalActivity` return token matching; `SwappedActivity` HTTPS `*.swapped.com` allowlist).

## 7. Backend Contract Alignment
- Keep `network/` request and response DTOs aligned with `WalletApp API` `/api/v1/*` envelopes (`ApiResponse<T>`, `PagedResponse<T>`).
- Handle staged onboarding states (`onboardingRequired`, `signupSessionToken`, `ConfirmEmailActivity`, `PhoneAuthActivity`) without persisting unauthenticated tokens prematurely.
- Ensure `AuthInterceptor` and `TokenAuthenticator` exclude public `/api/v1/auth/*` endpoints from bearer injection and refresh loops.

## 8. Tests and Quality Checks
Run unit tests and verify both Debug and R8-minified Release builds before opening a pull request:

```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

On Windows PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease --no-daemon
```

When native dependencies or packaging settings change, also verify 16 KB page alignment on the release APK (`zipalign -c -P 16 4 app/build/outputs/apk/release/app-release-unsigned.apk`). Add JUnit/Mockito regression tests under `app/src/test/` for bug fixes and security-sensitive logic. In the pull request, list exact commands and actual results. Never claim tests or device checks passed if they were not executed.

## 9. Pull Request Process
1. Create a focused branch from the expected base branch (`develop`).
2. Make the smallest coherent change that solves the problem completely.
3. Add or update unit tests, ProGuard rules (if applicable), and documentation.
4. Review the diff for secrets, keystores, `local.properties`, heap dumps, and unrelated edits.
5. Open a pull request using the repository template.
6. Respond to review feedback with technical explanations and focused follow-up commits.

Explain the problem, implementation, affected screens/layers, executed Gradle tasks, and security/UX/contract impact as applicable.

## 10. Commit Messages
Clear descriptive messages are encouraged. A conventional format is:

```text
type(scope): concise description
```

Examples: `fix(applock): treat passcode screen as lock gate only in verify mode`, `fix(send): preserve resolved safetix address across otp retries`, `test(security): cover paypal return token validation`.

Do not add co-author trailers or attribution for people or tools that did not author the commit. Respect the repository's configured identity and contribution policy.

## 11. Breaking Changes and Releases
Do not introduce breaking API, Room database schema, or deep-link changes silently. Document Room migrations or destructive fallback implications, required backend version compatibility, and Gradle property changes; update tests and docs; and flag the change in the pull request. Release signing and Play Store publishing decisions are made by maintainers.

## 12. Documentation
Update `README.md` incrementally when setup instructions, Gradle properties, supported Android SDK levels, architecture flows, or security features change. Use repository-relative paths and synthetic examples only.

## 13. Questions
Use Discussions if enabled, or open an issue with sufficient context. For vulnerabilities, follow [SECURITY.md](SECURITY.md).
