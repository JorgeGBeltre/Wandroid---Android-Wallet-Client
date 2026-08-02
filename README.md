# Wandroid — Android Wallet Client

[![Android App](https://img.shields.io/badge/Android-App_Java-teal)](https://developer.android.com/studio)
[![Hilt DI](https://img.shields.io/badge/Hilt-Dependency_Injection-blue)](https://dagger.dev/hilt/)
[![Room DB](https://img.shields.io/badge/Room-Database_Offline--First-orange)](https://developer.android.com/training/data-storage/room)
[![Retrofit](https://img.shields.io/badge/Retrofit-Networking-green)](https://square.github.io/retrofit/)
[![Clean Architecture](https://img.shields.io/badge/Architecture-Clean--MVVM-red)](https://developer.android.com/topic/architecture)
[![License](https://img.shields.io/badge/license-MIT-green)](LICENSE)

---

**Wandroid** is a production-grade, offline-first Android Wallet client designed for distributed financial applications. Built entirely in Java using modern Android practices, it implements a rigid **Clean Architecture** combined with **MVVM**, **Hilt Dependency Injection**, **Room Database** for local caching, and a robust **Retrofit/OkHttp** networking layer with automated **JWT Token Refresh**.

Whether deploying against a live .NET 8 Web API or running in the local sandbox **Demo Mode**, Wandroid ensures seamless payment processing, identity verification (KYC), and transactions history with enterprise-level security and responsive state management.

---

## Table of Contents

- [The Clean Architecture Refactor](#the-clean-architecture-refactor)
- [Overview](#overview)
- [Key Features](#key-features)
- [Installation and Setup](#installation-and-setup)
- [Package Structure](#package-structure)
- [Core Components and Code Examples](#core-components-and-code-examples)
- [Diagnostics and Troubleshooting](#diagnostics-and-troubleshooting)
- [Unit Testing](#unit-testing)
- [Complete Workflows](#complete-workflows)
- [Backend Integration](#backend-integration)
- [Changelog](#changelog)
- [License](#license)
- [Contact](#contact)

---

## The Clean Architecture Refactor

This project underwent a major architectural migration to elevate it from a legacy, coupled codebase into a professional structure ready for large development teams.

### Refactored Issues & Solutions

| Area | Before Refactor | Solution / Refactored Design |
|---|---|---|
| **Dependency Coupling** | ViewModels, Fragments, and Activities manually instantiated `RetrofitClient` and `TokenManager` | Migrated fully to **Hilt Dependency Injection**. Singletons and scoped instances are provided via Hilt Modules. |
| **Separation of Concerns** | Networking code (Retrofit enqueuing) was directly written inside UI Activities and Fragments | Implemented **Clean Architecture Layering**. ViewModels interact only with pure Java **Use Cases**, which call **Repository Interfaces**. |
| **Offline-First Support** | Real-session users relied purely on live networks; no caching was available | Configured a **Room Database cache** as the Single Source of Truth. The repositories automatically sync API data to Room. |
| **JWT Token Management** | Expiration of JWT tokens resulted in immediate 401 crashes or required manual logout | Configured OkHttp **`AuthInterceptor`** to append tokens and **`TokenAuthenticator`** to perform silent, synchronous token refreshes. |
| **State Management** | Fragment UI states were handled ad-hoc, leading to glitches during loading or errors | Implemented a unified **`Resource<T>`** wrapper representing `LOADING`, `SUCCESS`, `ERROR`, `EMPTY`, and `UNAUTHORIZED` states. |
| **Session Security** | Tokens were saved in clear text or unmanaged SharedPreferences | Migrated session storage to **`EncryptedSharedPreferences`** backed by Android Keystore (AES-256-GCM). |
| **Testability** | Lacked unit test files, making business validation prone to regression | Wrote comprehensive **JUnit & Mockito** unit tests for ViewModels and UseCases, validated via `.\gradlew.bat test`. |

---

## Overview

Wandroid leverages clean software boundaries. Business logic (Domain) contains zero Android references, ensuring complete isolation and testing capabilities. The repository (Data layer) acts as a mediator orchestrating local Room tables and remote HTTP endpoints.

---

## Key Features

### Clean Architecture & MVVM
- **Separation of Layers** — Pure domain models and use cases decoupled from database/network technologies.
- **Unidirectional Data Flow** — Views observe LiveData wrappers exposing the state of operations from ViewModels.

### Offline-First Database (Room)
- **Single Source of Truth** — UI renders data cached in Room. When network fetches complete, Room tables refresh and dynamically update the screen.
- **Robust Migrations Strategy** — Implemented schema migrations documentation specifying versioning, rollbacks, and column compatibility.
- **TypeConverters** — Custom conversion mapping complex types (Date timestamps) to SQLite primitives.

### Security, Authentication & Backup
- **Two-Factor Authentication (2FA)** — Authenticator-app linked TOTP enrollment (enable/verify/disable) and login gate.
- **Biometric Lock & Passcode** — Secure biometric unlock (`BiometricAuthManager`) and SHA-256 hashed passcode lock, with auto-re-lock on foreground.
- **Secure Mnemonic Reveal** — Multi-factor verified reveal (device biometrics + password + emailed OTP verification) of the real wallet BIP39 recovery phrase.
- **Hardware-backed Storage** — Secure token storage via `EncryptedSharedPreferences` backed by the Android Keystore.

### Networking & Security
- **Silent Token Refresh** — Intercepts `401 Unauthorized` responses and refreshes access tokens automatically using `/api/auth/refresh` without blocking UI.
- **Transport Security** — Encrypted headers injected on demand. Includes configuration for secure cleartext traffic.

### Scanners & OCR
- **Add Card OCR** — CameraX + ML Kit text recognition scanner (`CardScanActivity`) to read card numbers and expiries.
- **WalletConnect** — Real camera scanner for `wc:` QR codes.

### Localization & UX
- **In-App Translation** — Native language switching (English / Spanish) with Spanish as the default locale.

### Testing
- **JUnit 4 & Mockito** — Core business cases and ViewModel states validated with mocks and synchronous LiveData testing rules.

---

## Installation and Setup

### Step 1: Configure Firebase
1. Create a project in the [Firebase console](https://console.firebase.google.com/).
2. Register an Android app with the package name `com.wallet.wandroid`.
3. Download the `google-services.json` file and place it in: `Wandroid.Java/app/`.

### Step 2: Enable Google Sign-In
1. In the Firebase console, go to **Authentication** → **Sign-in method** and enable **Google**.
2. Copy the **Web client ID** that appears.
3. Paste it in `Wandroid.Java/app/src/main/res/values/strings.xml` in the `<string name="web_client_id">YOUR_WEB_CLIENT_ID</string>` tag.

### Step 3: SHA-1 for Emulator / Debug
To make Google Sign-In work locally, generate your SHA-1 signature by running:
```bash
# In Android Studio:
# Gradle -> app -> Tasks -> android -> signingReport
# Or via terminal:
keytool -list -v -keystore "%USERPROFILE%\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
```
Copy the obtained SHA-1 and add it to your Android app configuration in the Firebase console.

### Step 4: Configure PayPal (Sandbox)
1. Go to [PayPal Developer Portal](https://developer.paypal.com/) and create an application in the Dashboard (Sandbox).
2. Paste the credentials (Client ID and Secret) into the Backend configuration file (`src/WalletApp.API/appsettings.json` or via Docker environment variables).

---

## Package Structure

```text
Wandroid.Java/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/wallet/wandroid/
│   │   │   │   ├── core/           # Common classes and state management (Resource)
│   │   │   │   ├── di/             # Hilt Modules (Network, Database, Repositories)
│   │   │   │   ├── domain/         # Domain Layer (Models, Interfaces, UseCases)
│   │   │   │   ├── data/           # Data Layer (Room, Retrofit, Repositories Impl)
│   │   │   │   ├── presentation/   # Application ViewModels
│   │   │   │   ├── ui/             # Views (Activities, Fragments, Adapters)
│   │   │   │   └── WalletApplication.java
│   │   │   └── AndroidManifest.xml
│   │   └── test/                   # Unit tests for UseCases and ViewModels
│   └── build.gradle
├── .github/workflows/
│   └── ci.yml                      # Continuous Integration pipeline in GitHub
├── build.gradle
├── settings.gradle
└── README.md
```

---

## Core Components and Code Examples

### 1. State Wrapper — `Resource.java`
Represents the reactive state of the data flow in the UI.
```java
package com.wallet.wandroid.core;

public class Resource<T> {
    public enum Status { LOADING, SUCCESS, ERROR, EMPTY, UNAUTHORIZED }

    public final Status status;
    public final T data;
    public final String message;
    public final Throwable exception;

    // ... factory methods: success(data), loading(), error(msg, ex), etc.
}
```

### 2. Auto Token Refresh — `TokenAuthenticator.java`
Intercepts 401 responses, synchronously refreshes the JWT, and retries the request.
```java
@Singleton
public class TokenAuthenticator implements Authenticator {
    // ...
    @Override
    public Request authenticate(Route route, Response response) throws IOException {
        synchronized (this) {
            String currentToken = tokenManager.getToken();
            // Synchronously refreshes against the API
            String refreshedToken = refreshAccessToken(baseUrl, expiredToken, refreshToken);
            if (refreshedToken != null) {
                return response.request().newBuilder()
                        .header("Authorization", "Bearer " + refreshedToken)
                        .build();
            }
            // Redirects to Login if the refresh token expires
            redirectToLogin();
            return null;
        }
    }
}
```

### 3. Caching Offline-First — `WalletRepositoryImpl.java`
Combines local Room and Retrofit calls emitted reactively using `MediatorLiveData`.
```java
@Override
public LiveData<Resource<List<Wallet>>> getWallets(boolean forceRefresh) {
    MediatorLiveData<Resource<List<Wallet>>> result = new MediatorLiveData<>();
    result.setValue(Resource.loading());

    LiveData<List<WalletEntity>> dbSource = walletDao.getWallets();
    result.addSource(dbSource, entities -> {
        result.setValue(Resource.success(mapEntities(entities)));
    });

    if (forceRefresh) {
        api.getWallets(tokenManager.getBearerToken()).enqueue(new Callback<List<WalletDto>>() {
            @Override
            public void onResponse(Call<List<WalletDto>> call, Response<List<WalletDto>> response) {
                if (response.isSuccessful()) {
                    executor.execute(() -> {
                        walletDao.deleteAll();
                        walletDao.insertAll(mapToEntities(response.body()));
                    });
                }
            }
            // ...
        });
    }
    return result;
}
```

---

## Diagnostics and Troubleshooting

### Room SQLite Primary Keys Exception
```text
You must annotate primary keys with @NonNull. "id" is nullable.
```
**Cause:** Room does not support nullable primary keys to comply with SQL integrity standards.  
**Solution:** Ensure that Room identifiers are annotated with `@NonNull` from `androidx.annotation.NonNull`.

### Google Sign-in Issues (Error 12500 / 10)
**Cause:** SHA-1 signature not registered in Firebase Console or incorrect `web_client_id`.  
**Solution:** Run `signingReport` in Android Studio, copy the SHA-1 signature in the "Your apps" section of Firebase Settings, and download the updated `google-services.json` file.

---

## Unit Testing

The project contains automated unit tests to ensure the integrity of the business logic.

### Running Tests
Run the unit test suite via console with:
```bash
.\gradlew.bat test --no-daemon
```

### Test Example — `LoginUseCaseTest.java`
```java
public class LoginUseCaseTest {
    @Rule
    public InstantTaskExecutorRule instantExecutorRule = new InstantTaskExecutorRule();
    @Mock
    private AuthRepository authRepository;
    private LoginUseCase loginUseCase;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        loginUseCase = new LoginUseCase(authRepository);
    }

    @Test
    public void loginSuccess_returnsUser() {
        User mockUser = new User("123", "test@wallet.com", "Test User", "VERIFIED");
        MutableLiveData<Resource<User>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.success(mockUser));

        when(authRepository.login("test@wallet.com", "password")).thenReturn(liveData);

        Resource<User> result = loginUseCase.execute("test@wallet.com", "password").getValue();

        assertNotNull(result);
        assertEquals(Resource.Status.SUCCESS, result.status);
        assertEquals(mockUser, result.data);
    }
}
```

---

## Complete Workflows

### Offline-First Synchronization Workflow
```
UI/Fragment                 HomeViewModel               WalletRepository            Room Database             Backend API
    │                             │                            │                          │                        │
    │────── loadWallets() ───────►│                            │                          │                        │
    │                             │────── executeUseCase ─────►│                          │                        │
    │                             │                            │─── Observes locally ────►│                        │
    │                             │                            │◄── Returns cache ────────│                        │
    │◄───── Renders cache ────────│◄──────── Emits data ───────│                          │                        │
    │                             │                            │                                                   │
    │                             │                            │──────── GET Request (Network Async) ─────────────►│
    │                             │                            │◄─────── Returns 200 OK (List<WalletDto>) ─────────│
    │                             │                            │─── Saves in background ──────────────────────────►│
    │                             │                            │    (Deletes old & Inserts new)                    │
    │                             │                            │◄── Room automatically notifies ───────────────────│
    │◄───── Updates Screen ───────│◄──────── Emits data ───────│                                                   │
```

---

## Backend Integration

Wandroid works in direct synchrony with the Docker container backend of the Wallet-App ecosystem.

### Run Database and Local Server
To spin up PostgreSQL, Redis, and the API locally for mobile network testing:
1. Ensure you have [Docker Desktop](https://www.docker.com/products/docker-desktop/) installed.
2. From the root of the general `Wallet-App` directory, run:
   ```bash
   docker-compose up --build -d
   ```
3. The database and API will run in the background, listening to requests on the mapped host ports.

---

## Changelog

### 2026-07-05 — Two-Factor Authentication, Secure Recovery Phrase Export, Real KYC & Multi-language Support

**Security & Authentication**
- Implemented real **Two-Factor Authentication (2FA TOTP)** enrollment (enable/verify/disable) and verification during login.
- Replaced the hardcoded static recovery phrase with a **secure multi-factor reveal flow** (biometrics + password + emailed OTP verification) that fetches the real encrypted mnemonic from the backend.

**Identity Verification (KYC)**
- Cleaned up the local identity verification simulation. Wired the real backend `GET /kyc/token` endpoint to launch the Sumsub SDK and handle configuration errors gracefully.

**Localization & UX**
- Implemented an **in-app language switcher** supporting English and Spanish, with Spanish configured as the default locale. Translated all user-facing layouts and strings.

### 2026-06-29 — Real blockchain wiring, security lock, scanners

**Safetix RET — P2P transfers**
- Receive screen shows a rotating **safetix RET** QR (TOTP, regenerated every 30s) and registers it with the backend each tick (`ReceiveViewModel` + `RetRemoteDataSource`).
- Send flow is no longer simulated: it **resolves** the scanned RET to a real recipient address, **requests a transaction OTP**, and **broadcasts** via `POST /wallet/send`. Added a **network picker** (SOL/ETH/BTC) on the send screen.

**Wallet data — out of mock**
- Home shows **real balances** (`GET /wallet/balance`, total USD + per-asset) and the transactions screen shows **real history** (`GET /wallet/transactions`), cached to Room. New `WalletBalance`/`AssetBalance` domain models, `GetBalanceUseCase`, and `TransactionRemoteDataSource`. Demo Mode still synthesizes data offline.

**Security — app lock**
- Added **biometric unlock** via the AndroidX Biometric library (`BiometricAuthManager`, `BiometricLockActivity`) wired to the Settings toggle.
- Made the **passcode real** (SHA-256 hash in `EncryptedSharedPreferences`; `PasscodeActivity` SET/VERIFY modes).
- Added **app re-lock on foreground** via `ProcessLifecycleOwner` (`AppLockManager`): returning from the background prompts passcode or biometric.

**Scanners**
- **WalletConnect** now opens the **live camera** to read `wc:` QR codes (was a static mock).
- **Add card** now opens a real **CameraX + ML Kit OCR** scanner (`CardScanActivity`) that reads the card number (Luhn-validated) and expiry, with a **torch** toggle and higher analysis resolution for embossed cards.
- Card number field **auto-groups** digits as `5342 1763 2005 5969`.
- Fixed the QR scanner opening in landscape — added a **portrait-locked** `PortraitCaptureActivity`.

---

## License

Licensed under the **MIT License**. See [LICENSE](LICENSE) for details.

---

## Contact

Author: **Jorge Gaspar Beltre Rivera**  
Project: **Wandroid - Android Wallet Client**

<p align="center">
  <a href="https://www.linkedin.com/in/jorge-gaspar-beltre-rivera/" target="_blank"><img src="https://user-images.githubusercontent.com/74038190/235294012-0a55e343-37ad-4b0f-924f-c8431d9d2483.gif" alt="LinkedIn" width="100"></a>
  <a href="https://github.com/JorgeGBeltre" target="_blank"><img src="https://user-images.githubusercontent.com/74038190/212257468-1e9a91f1-b626-4baa-b15d-5c385dfa7ed2.gif" alt="GitHub" width="100"></a>
  <a href="mailto:Jorgegaspar3021@gmail.com"><img src="https://user-images.githubusercontent.com/74038190/216122065-2f028bae-25d6-4a3c-bc9f-175394ed5011.png" alt="E-Mail" width="100"></a>
</p>

---

## Support

This project is developed independently.

Even a small contribution helps me dedicate more time to development, testing, and releasing new features.

<p align="center">
  <a href="https://www.paypal.com/donate/?hosted_button_id=2VLA8BWT967LU">
    <img src="https://www.paypalobjects.com/webstatic/icon/pp258.png"
         alt="Donate with PayPal"
         height="60">
  </a>
</p>
