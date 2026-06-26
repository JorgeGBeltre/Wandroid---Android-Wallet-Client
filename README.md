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

Wandroid leverages clean software boundaries. Lógica de negocio (Domain) contains zero Android references, ensuring complete isolation and testing capabilities. El repositorio (Data layer) acts as a mediator orchestrating local Room tables and remote HTTP endpoints.

---

## Key Features

### Clean Architecture & MVVM
- **Separation of Layers** — Pure domain models and use cases decoupled from database/network technologies.
- **Unidirectional Data Flow** — Views observe LiveData wrappers exposing the state of operations from ViewModels.

### Offline-First Database (Room)
- **Single Source of Truth** — UI renders data cached in Room. When network fetches complete, Room tables refresh and dynamically update the screen.
- **Robust Migrations Strategy** — Implemented schema migrations documentation specifying versioning, rollbacks, and column compatibility.
- **TypeConverters** — Custom conversion mapping complex types (Date timestamps) to SQLite primitives.

### Networking & Security
- **Silent Token Refresh** — Intercepts `401 Unauthorized` responses and refreshes access tokens automatically using `/api/auth/refresh` without blocking UI.
- **Transport Security** — Encrypted headers injected on demand. Includes configuration for secure cleartext traffic.
- **Secure Prefs** — Secure, hardware-backed token storage via `EncryptedSharedPreferences`.

### Testing
- **JUnit 4 & Mockito** — Core business cases and ViewModel states validated with mocks and síncrono LiveData testing rules.

---

## Installation and Setup

### Paso 1: Configurar Firebase
1. Crea un proyecto en la consola de [Firebase](https://console.firebase.google.com/).
2. Registra una app de Android con el Package Name `com.wallet.wandroid`.
3. Descarga el archivo `google-services.json` y colócalo en: `Wandroid.Java/app/`.

### Paso 2: Activar Google Sign-In
1. En la consola de Firebase, ve a **Authentication** → **Sign-in method** y habilita **Google**.
2. Copia el **ID de cliente web** que aparece.
3. Pégalo en `Wandroid.Java/app/src/main/res/values/strings.xml` en el tag `<string name="web_client_id">TU_CLIENT_ID_WEB</string>`.

### Paso 3: SHA-1 para Emulador / Debug
Para que funcione Google Sign-In localmente, genera tu firma SHA-1 ejecutando:
```bash
# En Android Studio:
# Gradle -> app -> Tasks -> android -> signingReport
# O por terminal:
keytool -list -v -keystore "%USERPROFILE%\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
```
Copia el SHA-1 obtenido y agrégalo en la configuración de tu app de Android dentro de la consola de Firebase.

### Paso 4: Configurar PayPal (Sandbox)
1. Ve a [PayPal Developer Portal](https://developer.paypal.com/) y crea una app en el Dashboard (Sandbox).
2. Pega las credenciales (Client ID y Secret) en el archivo de configuración del Backend (`src/WalletApp.API/appsettings.json` o mediante variables de entorno Docker).

---

## Package Structure

```text
Wandroid.Java/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/wallet/wandroid/
│   │   │   │   ├── core/           # Clases comunes y gestión de estados (Resource)
│   │   │   │   ├── di/             # Módulos Hilt (Network, Database, Repositories)
│   │   │   │   ├── domain/         # Capa de Dominio (Modelos, Interfaces, UseCases)
│   │   │   │   ├── data/           # Capa de Datos (Room, Retrofit, Repositories Impl)
│   │   │   │   ├── presentation/   # ViewModels de la aplicación
│   │   │   │   ├── ui/             # Views (Activities, Fragments, Adapters)
│   │   │   │   └── WalletApplication.java
│   │   │   └── AndroidManifest.xml
│   │   └── test/                   # Pruebas unitarias de UseCases y ViewModels
│   └── build.gradle
├── .github/workflows/
│   └── ci.yml                      # Pipeline de Integración Continua en GitHub
├── build.gradle
├── settings.gradle
└── README.md
```

---

## Core Components and Code Examples

### 1. State Wrapper — `Resource.java`
Representa el estado reactivo del flujo de datos en la UI.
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
Intercepta respuestas 401, refresca síncronamente el JWT y reintenta la petición.
```java
@Singleton
public class TokenAuthenticator implements Authenticator {
    // ...
    @Override
    public Request authenticate(Route route, Response response) throws IOException {
        synchronized (this) {
            String currentToken = tokenManager.getToken();
            // Refresca síncronamente contra la API
            String refreshedToken = refreshAccessToken(baseUrl, expiredToken, refreshToken);
            if (refreshedToken != null) {
                return response.request().newBuilder()
                        .header("Authorization", "Bearer " + refreshedToken)
                        .build();
            }
            // Redirige al Login si expira el refresh token
            redirectToLogin();
            return null;
        }
    }
}
```

### 3. Caching Offline-First — `WalletRepositoryImpl.java`
Combina Room local y llamadas de Retrofit emitidas reactivamente mediante `MediatorLiveData`.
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
**Causa:** Room no admite claves primarias que puedan ser nulas para cumplir con el estándar SQL de integridad.
**Solución:** Asegurar que los identificadores de Room estén anotados con `@NonNull` de `androidx.annotation.NonNull`.

### Problemas de Google Sign-in (Error 12500 / 10)
**Causa:** Firma SHA-1 no registrada en Firebase Console o `web_client_id` erróneo.
**Solución:** Ejecuta `signingReport` en Android Studio, copia la firma SHA-1 en la sección "Tus apps" de Firebase Settings y descarga el archivo actualizado `google-services.json`.

---

## Unit Testing

El proyecto contiene pruebas unitarias automatizadas para asegurar la integridad de la lógica de negocio.

### Ejecución de Pruebas
Ejecuta la suite de pruebas unitarias por consola con:
```bash
.\gradlew.bat test --no-daemon
```

### Ejemplo de Prueba — `LoginUseCaseTest.java`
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

### Flujo de Sincronización Offline-First
```
UI/Fragment                 HomeViewModel               WalletRepository            Room Database             Backend API
    │                             │                            │                          │                        │
    │────── loadWallets() ───────►│                            │                          │                        │
    │                             │────── executeUseCase ─────►│                          │                        │
    │                             │                            │─── Observa localmente ──►│                        │
    │                             │                            │◄── Retorna caché ────────│                        │
    │◄───── Renderiza caché ──────│◄──────── Emite datos ──────│                          │                        │
    │                             │                            │                                                   │
    │                             │                            │──────── Solicitud GET (Network Async) ───────────►│
    │                             │                            │◄─────── Retorna 200 OK (List<WalletDto>) ─────────│
    │                             │                            │─── Guarda en segundo plano ──────────────────────►│
    │                             │                            │    (Elimina antiguo & Inserta nuevo)              │
    │                             │                            │◄── Room notifica automáticamente ─────────────────│
    │◄───── Actualiza Pantalla ───│◄──────── Emite datos ──────│                                                   │
```

---

## Backend Integration

Wandroid funciona en sincronía directa con el backend de contenedores Docker del ecosistema Wallet-App.

### Ejecutar Base de Datos y Servidor Local
Para levantar PostgreSQL, Redis y la API localmente para pruebas de red móvil:
1. Asegúrate de tener instalado [Docker Desktop](https://www.docker.com/products/docker-desktop/).
2. Desde la raíz del directorio general de `Wallet-App` ejecuta:
   ```bash
   docker-compose up --build -d
   ```
3. La base de datos y la API se ejecutarán en segundo plano, escuchando peticiones en los puertos mapeados del host.

---

## License

Licensed under the **MIT License**. See [LICENSE](LICENSE) for details.

---

## Contact

Author: **Jorge Gaspar Beltre Rivera**  
Project: **Wandroid - Android Wallet Client**

 [![GitHub](https://img.shields.io/badge/GitHub-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/JorgeGBeltre)
 [![LinkedIn](https://img.shields.io/badge/LinkedIn-0A66C2?style=for-the-badge&logo=linkedin&logoColor=white)](https://www.linkedin.com/in/jorge-gaspar-beltre-rivera/)
 [![Email](https://img.shields.io/badge/Email-EA4335?style=for-the-badge&logo=gmail&logoColor=white)](mailto:Jorgegaspar3021@gmail.com)

---

## Support

This project is developed independently. If this refactor helps you structure high-scale Android applications:

 [![Buy Me a Coffee](https://img.shields.io/badge/Buy_Me_a_Coffee-FFDD00?style=for-the-badge&logo=buy-me-a-coffee&logoColor=black)](https://www.paypal.com/donate/?hosted_button_id=2VLA8BWT967LU)
