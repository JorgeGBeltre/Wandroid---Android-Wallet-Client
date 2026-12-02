# Wandroid — Android Wallet Client

[![Android App](https://img.shields.io/badge/Android-App_Java-teal)](https://developer.android.com/studio)
[![Hilt DI](https://img.shields.io/badge/Hilt-Dependency_Injection-blue)](https://dagger.dev/hilt/)
[![Room DB](https://img.shields.io/badge/Room-Database_Offline--First-orange)](https://developer.android.com/training/data-storage/room)
[![Retrofit](https://img.shields.io/badge/Retrofit-Networking-green)](https://square.github.io/retrofit/)
[![NFC EMV Contactless](https://img.shields.io/badge/NFC-EMV%20Contactless-orange)](https://developer.android.com/guide/topics/connectivity/nfc)
[![Clean Architecture](https://img.shields.io/badge/Architecture-Clean--MVVM-red)](https://developer.android.com/topic/architecture)
[![License](https://img.shields.io/badge/license-MIT-green)](LICENSE)

---

**Wandroid** is a production-grade, offline-first Android Wallet client designed for distributed financial applications. Built entirely in Java using modern Android practices, it implements a rigid **Clean Architecture** combined with **MVVM**, **Hilt Dependency Injection**, **Room Database** for local caching, and a robust **Retrofit/OkHttp** networking layer with automated **JWT Token Refresh**.

Whether deploying against a live .NET 10 Web API or running in the local sandbox **Demo Mode**, Wandroid delivers secure multi-currency asset management, contactless NFC/EMV card scanning, multi-factor onboarding verification, and enterprise-level security.

---

## Table of Contents

- [The Clean Architecture Refactor](#the-clean-architecture-refactor)
- [Overview](#overview)
- [Key Features](#key-features)
- [Installation and Setup](#installation-and-setup)
- [Package Structure](#package-structure)
- [Core Components and Code Examples](#core-components-and-code-examples)
  - [1. State Wrapper — Resource.java](#1-state-wrapper--resourcejava)
  - [2. Auto Token Refresh — TokenAuthenticator.java](#2-auto-token-refresh--tokenauthenticatorjava)
  - [3. Offline-First Caching — WalletRepositoryImpl.java](#3-offline-first-caching--walletrepositoryimpljava)
  - [4. Contactless NFC EMV Scanning — NfcScanBottomSheetDialogFragment.java](#4-contactless-nfc-emv-scanning--nfcscanbottomsheetdialogfragmentjava)
- [Diagnostics and Troubleshooting](#diagnostics-and-troubleshooting)
- [Unit Testing](#unit-testing)
- [Complete Workflows](#complete-workflows)
  - [Offline-First Synchronization Workflow](#offline-first-synchronization-workflow)
  - [Multi-Step Onboarding & Verification Flow](#multi-step-onboarding--verification-flow)
- [Backend Integration](#backend-integration)
- [Changelog](#changelog)
- [License](#license)
- [Contact](#contact)
- [Support](#support)

---

## The Clean Architecture Refactor

This project underwent a major architectural migration to elevate it from a legacy, coupled codebase into a professional structure ready for large development teams.

### Refactored Issues & Solutions

| Area | Before Refactor | Solution / Refactored Design |
|---|---|---|
| **Dependency Coupling** | ViewModels, Fragments, and Activities manually instantiated `RetrofitClient` and `TokenManager` | Migrated fully to **Hilt Dependency Injection**. Singletons and scoped instances are provided via Hilt Modules. |
| **Separation of Concerns** | Networking code (Retrofit enqueuing) was directly written inside UI Activities and Fragments | Implemented **Clean Architecture Layering**. ViewModels interact only with pure Java **Use Cases**, which call **Repository Interfaces**. |
| **Offline-First Support** | Real-session users relied purely on live networks; no caching was available | Configured a **Room Database cache** as the Single Source of Truth. Repositories automatically sync API data to Room. |
| **JWT Token Management** | Expiration of JWT tokens resulted in immediate 401 crashes or required manual logout | Configured OkHttp **`AuthInterceptor`** to append tokens and **`TokenAuthenticator`** to perform silent, synchronous token refreshes. |
| **Onboarding Routing** | Login blindly assumed all authenticated accounts had activated wallets | Integrated **`OnboardingRequired`** routing to navigate pending users through Email OTP, Phone OTP, and Terms screens before launching `MainActivity`. |
| **Contactless Payments** | Relied purely on manual card typing or Camera OCR | Added **Contactless NFC/EMV reader** via ISO-DEP APDU processing and backend tokenization. |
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

### Multi-Step Onboarding & Staged Verification
- **Multi-Method Signup** — Register with Email/Password, E.164 formatted Phone numbers, or Google Sign-In.
- **Pending Account Flow** — Seamlessly detects `onboardingRequired` accounts on login/registration and routes to `ConfirmEmailActivity` or `PhoneAuthActivity`.
- **OTP Verification & Resend** — Single-use OTP confirmation with automated countdown timers and resend handling.

### Contactless NFC & Camera OCR Card Scanner
- **Contactless NFC EMV Scanner** — Reads physical contactless payment cards (Visa, Mastercard, Amex, Discover) via Android `NfcAdapter` / ISO-DEP APDUs.
- **Interactive NFC BottomSheet** — Premium UI featuring a live animated radar pulse, tactile haptic feedback, status indicators, and fallback options.
- **CameraX + ML Kit OCR** — Optical character recognition scanner (`CardScanActivity`) to capture card details with torch toggle and Luhn validation.

### Offline-First Database (Room)
- **Single Source of Truth** — UI renders data cached in Room. When network fetches complete, Room tables refresh and dynamically update the screen.
- **TypeConverters** — Custom conversion mapping complex types (Date timestamps) to SQLite primitives.

### Security, Authentication & Backup
- **Two-Factor Authentication (2FA)** — Authenticator-app linked TOTP enrollment (enable/verify/disable) and login gate.
- **Biometric Lock & Passcode** — Secure biometric unlock (`BiometricAuthManager`, `BiometricLockActivity`) and SHA-256 hashed passcode lock, with auto-re-lock on app backgrounding.
- **Secure Mnemonic Reveal** — Multi-factor verified reveal (device biometrics + password + emailed OTP verification) of the real wallet BIP39 recovery phrase.
- **Hardware-backed Storage** — Secure token storage via `EncryptedSharedPreferences` backed by the Android Keystore.

### Networking & Resilience
- **Silent Token Refresh** — Intercepts `401 Unauthorized` responses and refreshes access tokens automatically using `/api/v1/auth/refresh` without blocking UI.
- **Rotating Safetix RET Transfers** — Generates and scans dynamic rotating QR tokens (30s TOTP) for instant P2P transfers.

---

## Installation and Setup

### Step 1: Configure Firebase
1. Create a project in the [Firebase console](https://console.firebase.google.com/).
2. Register an Android app with the package name `com.wallet.wandroid`.
3. Download the `google-services.json` file and place it in: `app/`.

### Step 2: Enable Google Sign-In
1. In the Firebase console, go to **Authentication** → **Sign-in method** and enable **Google**.
2. Copy the **Web client ID** that appears.
3. Paste it in `app/src/main/res/values/strings.xml` in the `<string name="web_client_id">YOUR_WEB_CLIENT_ID</string>` tag.

### Step 3: Enable NFC on Device / Emulator
1. For physical testing, ensure **NFC** is enabled under Android Settings.
2. For emulator testing, use Android Studio NFC Card Emulation or hardware passthrough.

---

## Package Structure

```text
Wandroid---Android-Wallet-Client/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/wallet/wandroid/
│   │   │   │   ├── core/           # Common classes and state management (Resource)
│   │   │   │   ├── di/             # Hilt Modules (Network, Database, Repositories)
│   │   │   │   ├── domain/         # Domain Layer (Models, Interfaces, UseCases)
│   │   │   │   ├── data/           # Data Layer (Room, Retrofit, Repositories Impl)
│   │   │   │   ├── network/        # Retrofit ApiService and Request/Response DTOs
│   │   │   │   ├── presentation/   # Application ViewModels
│   │   │   │   ├── ui/             # Views (Activities, Fragments, BottomSheets, Adapters)
│   │   │   │   │   ├── auth/       # Login, Register, ConfirmEmail, PhoneAuth, BiometricLock
│   │   │   │   │   ├── card/       # CardScan, NfcScanBottomSheetDialogFragment
│   │   │   │   │   ├── home/       # Balances, Asset lists
│   │   │   │   │   ├── send/       # SendCrypto, Safetix RET
│   │   │   │   │   └── main/       # MainActivity
│   │   │   │   └── WalletApplication.java
│   │   │   └── AndroidManifest.xml
│   │   └── test/                   # Unit tests for UseCases and ViewModels
│   └── build.gradle
├── build.gradle
├── settings.gradle
└── README.md
```

---

## Core Components and Code Examples

### 1. State Wrapper — `Resource.java`
Represents the reactive state of data flows in the UI.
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
    @Override
    public Request authenticate(Route route, Response response) throws IOException {
        synchronized (this) {
            String currentToken = tokenManager.getToken();
            String refreshedToken = refreshAccessToken(baseUrl, currentToken, tokenManager.getRefreshToken());
            if (refreshedToken != null) {
                return response.request().newBuilder()
                        .header("Authorization", "Bearer " + refreshedToken)
                        .build();
            }
            redirectToLogin();
            return null;
        }
    }
}
```

### 3. Offline-First Caching — `WalletRepositoryImpl.java`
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

### 4. Contactless NFC EMV Scanning — `NfcScanBottomSheetDialogFragment.java`
Handles ISO-DEP contactless card reader sessions with pulse animation and tactile feedback.
```java
@Override
public void onTagDiscovered(Tag tag) {
    IsoDep isoDep = IsoDep.get(tag);
    if (isoDep != null) {
        try {
            isoDep.connect();
            byte[] selectPpse = new byte[] { (byte)0x00, (byte)0xA4, (byte)0x04, (byte)0x00, ... };
            byte[] response = isoDep.transceive(selectPpse);
            // Parse EMV AID and Track 2 / PAN
            requireActivity().runOnUiThread(() -> onCardReadSuccess(cardData));
        } finally {
            isoDep.close();
        }
    }
}
```

---

## Diagnostics and Troubleshooting

### Room SQLite Primary Keys Exception
```text
You must annotate primary keys with @NonNull. "id" is nullable.
```
**Solution:** Ensure Room identifiers are annotated with `@NonNull` from `androidx.annotation.NonNull`.

### Google Sign-in Issues (Error 12500 / 10)
**Solution:** Run `signingReport` in Android Studio, register the SHA-1 in Firebase Console, and download the updated `google-services.json`.

---

## Unit Testing

Run the automated test suite with:
```bash
.\gradlew.bat test --no-daemon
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

### Multi-Step Onboarding & Verification Flow
```
RegisterActivity / LoginActivity
    │
    ├── [New User / Pending] ──► ConfirmEmailActivity (Email OTP Verification)
    │                                  │
    │                                  ▼
    │                            PhoneAuthActivity (Phone SMS OTP Verification)
    │                                  │
    │                                  ▼
    │                            Accept Terms & Conditions Dialog
    │                                  │
    │                                  ▼
    │                            Complete Signup (Activate Wallet & Generate HD Keys)
    │                                  │
    └── [Activated Account] ───────────┴──► MainActivity
```

---

## Backend Integration

Wandroid works in direct synchrony with the .NET 10 Web API backend.

To spin up PostgreSQL, Redis, and the API locally:
```bash
docker compose up --build -d
```

---

## Changelog

### 2026-08-25 — Contactless NFC/EMV Scanning & Staged Onboarding Integration

**NFC & Contactless Card Payments**
- Integrated **NFC EMV Contactless Card Scanner** (`NfcScanBottomSheetDialogFragment`) using ISO-DEP to read PAN and expiration dates directly from physical cards.
- Added live animated radar pulse, haptic feedback, and fallback to CameraX OCR.
- Integrated `POST /api/v1/cards/tokenize-nfc` to tokenize cards securely under AES-256-GCM.

**Onboarding & Staged Verification**
- Updated `RegisterActivity` to route new users to `ConfirmEmailActivity`.
- Updated `LoginActivity` to detect `onboardingRequired: true` and guide pending accounts to their respective verification step (`EmailVerification` or `PhoneVerification`).
- Added DTO models: `SignupEmailRequest`, `SignupPhoneRequest`, `SignupSessionResponse`, `VerifyOtpRequest`, `SendVerificationOtpRequest`, `AcceptTermsRequest`, `CompleteSignupRequest`.
- Mapped all new onboarding endpoints in `ApiService`.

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

This project is developed independently. Contributions help maintain and expand the ecosystem.

<p align="center">
  <a href="https://www.paypal.com/donate/?hosted_button_id=2VLA8BWT967LU">
    <img src="https://www.paypalobjects.com/webstatic/icon/pp258.png" alt="Donate with PayPal" height="60">
  </a>
</p>
