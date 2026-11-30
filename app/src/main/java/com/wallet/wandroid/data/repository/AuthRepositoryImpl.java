package com.wallet.wandroid.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.MediatorLiveData;
import com.wallet.wandroid.BuildConfig;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.User;
import com.wallet.wandroid.domain.repository.AuthRepository;
import com.wallet.wandroid.network.AuthResponse;
import com.wallet.wandroid.network.TwoFactorSetupResponse;
import com.wallet.wandroid.network.TwoFactorStatusResponse;
import com.wallet.wandroid.util.DemoData;
import com.wallet.wandroid.util.TokenManager;
import com.wallet.wandroid.data.local.WalletDatabase;
import com.wallet.wandroid.data.remote.AuthRemoteDataSource;
import java.util.concurrent.Executor;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class AuthRepositoryImpl implements AuthRepository {
    private final AuthRemoteDataSource remoteDataSource;
    private final TokenManager tokenManager;
    private final WalletDatabase walletDatabase;
    private final Executor executor;

    @Inject
    public AuthRepositoryImpl(AuthRemoteDataSource remoteDataSource, TokenManager tokenManager, WalletDatabase walletDatabase, Executor executor) {
        this.remoteDataSource = remoteDataSource;
        this.tokenManager = tokenManager;
        this.walletDatabase = walletDatabase;
        this.executor = executor;
    }

    private void persistAuthenticatedSession(String accessToken, String refreshToken, User user, String kycStatus) {
        String previousUserId = tokenManager.getUserId();
        if (previousUserId != null && user.getId() != null && !previousUserId.equals(user.getId())) {
            tokenManager.clearPasscode();
            tokenManager.setBiometricEnabled(false);
            executor.execute(walletDatabase::clearAllTables);
        }
        tokenManager.saveSession(accessToken, refreshToken, user.getId(), user.getEmail(), user.getFullName(), kycStatus);
        com.wallet.wandroid.util.AppLockManager.notifyUnlocked();
    }

    @Override
    public LiveData<Resource<User>> login(String email, String password) {
        // Demo-mode login shortcut is a debug-only convenience (offline, no backend).
        // Gated behind BuildConfig.DEBUG so it can never be triggered in a release
        // build, even if someone learns/guesses the demo credentials.
        if (BuildConfig.DEBUG && "demo@wallet.com".equalsIgnoreCase(email) && "1234".equals(password)) {
            MutableLiveData<Resource<User>> liveData = new MutableLiveData<>();
            User demoUser = new User("demo-user-id", "demo@wallet.com", "Demo User", "APPROVED");
            persistAuthenticatedSession(
                    DemoData.DEMO_TOKEN,
                    "demo-refresh-token",
                    demoUser,
                    demoUser.getKycStatus()
            );
            liveData.setValue(Resource.success(demoUser));
            return liveData;
        }

        LiveData<Resource<AuthResponse>> source = remoteDataSource.login(email, password);
        MediatorLiveData<Resource<User>> mediator = new MediatorLiveData<>();
        mediator.setValue(Resource.loading());
        mediator.addSource(source, resource -> {
            if (resource.status == Resource.Status.SUCCESS && resource.data != null) {
                AuthResponse auth = resource.data;
                User user = new User(auth.userId, auth.email, auth.fullName, auth.kycStatus,
                        auth.requiresTwoFactor, auth.onboardingRequired, auth.nextStep, auth.signupSessionToken);
                if (auth.accessToken != null && !auth.accessToken.isEmpty()) {
                    // Normal login — save the session immediately.
                    persistAuthenticatedSession(auth.accessToken, auth.refreshToken, user, auth.kycStatus);
                }
                // requiresTwoFactor == true: the backend returned no tokens, so we do NOT save a
                // session here — LoginActivity routes to the 2FA code dialog and completes the
                // login via verifyLogin2fa().
                mediator.setValue(Resource.success(user));
            } else if (resource.status == Resource.Status.ERROR) {
                mediator.setValue(Resource.error(resource.message, null));
            }
        });

        return mediator;
    }

    @Override
    public LiveData<Resource<User>> verifyLogin2fa(String email, String password, String code) {
        LiveData<Resource<AuthResponse>> source = remoteDataSource.verifyLogin2fa(email, password, code);
        MediatorLiveData<Resource<User>> mediator = new MediatorLiveData<>();
        mediator.setValue(Resource.loading());
        mediator.addSource(source, resource -> {
            if (resource.status == Resource.Status.SUCCESS && resource.data != null) {
                AuthResponse auth = resource.data;
                User user = new User(auth.userId, auth.email, auth.fullName, auth.kycStatus,
                        auth.requiresTwoFactor, auth.onboardingRequired, auth.nextStep, auth.signupSessionToken);
                // A valid password + TOTP code returns full tokens — save the session so the user is signed in.
                persistAuthenticatedSession(auth.accessToken, auth.refreshToken, user, auth.kycStatus);
                mediator.setValue(Resource.success(user));
            } else if (resource.status == Resource.Status.ERROR) {
                mediator.setValue(Resource.error(resource.message, null));
            }
        });

        return mediator;
    }

    @Override
    public LiveData<Resource<User>> googleLogin(String firebaseIdToken) {
        LiveData<Resource<AuthResponse>> source = remoteDataSource.googleLogin(firebaseIdToken);
        MediatorLiveData<Resource<User>> mediator = new MediatorLiveData<>();
        mediator.setValue(Resource.loading());
        mediator.addSource(source, resource -> {
            if (resource.status == Resource.Status.SUCCESS && resource.data != null) {
                AuthResponse auth = resource.data;
                User user = new User(auth.userId, auth.email, auth.fullName, auth.kycStatus,
                        auth.requiresTwoFactor, auth.onboardingRequired, auth.nextStep, auth.signupSessionToken);
                if (auth.accessToken != null && !auth.accessToken.isEmpty()) {
                    // Existing / already-verified account — sign in immediately.
                    persistAuthenticatedSession(auth.accessToken, auth.refreshToken, user, auth.kycStatus);
                }
                // First-time Google user: the backend emailed an OTP and returned no tokens, so
                // we do NOT save a session here — LoginActivity routes to the confirmation screen.
                mediator.setValue(Resource.success(user));
            } else if (resource.status == Resource.Status.ERROR) {
                mediator.setValue(Resource.error(resource.message, null));
            }
        });

        return mediator;
    }

    @Override
    public LiveData<Resource<User>> activate(String email, String code) {
        LiveData<Resource<AuthResponse>> source = remoteDataSource.activate(email, code);
        MediatorLiveData<Resource<User>> mediator = new MediatorLiveData<>();
        mediator.setValue(Resource.loading());
        mediator.addSource(source, resource -> {
            if (resource.status == Resource.Status.SUCCESS && resource.data != null) {
                AuthResponse auth = resource.data;
                User user = new User(auth.userId, auth.email, auth.fullName, auth.kycStatus,
                        auth.requiresTwoFactor, auth.onboardingRequired, auth.nextStep, auth.signupSessionToken);
                // Activation returns full tokens — save the session so the user is signed in.
                persistAuthenticatedSession(auth.accessToken, auth.refreshToken, user, auth.kycStatus);
                mediator.setValue(Resource.success(user));
            } else if (resource.status == Resource.Status.ERROR) {
                mediator.setValue(Resource.error(resource.message, null));
            }
        });

        return mediator;
    }

    @Override
    public LiveData<Resource<User>> register(String email, String password, String fullName) {
        LiveData<Resource<AuthResponse>> source = remoteDataSource.register(email, password, fullName);
        MediatorLiveData<Resource<User>> mediator = new MediatorLiveData<>();
        mediator.setValue(Resource.loading());
        mediator.addSource(source, resource -> {
            if (resource.status == Resource.Status.SUCCESS && resource.data != null) {
                AuthResponse auth = resource.data;
                User user = new User(auth.userId, auth.email, auth.fullName, auth.kycStatus,
                        auth.requiresTwoFactor, auth.onboardingRequired, auth.nextStep, auth.signupSessionToken);
                if (auth.accessToken != null && !auth.accessToken.isEmpty()) {
                    persistAuthenticatedSession(auth.accessToken, auth.refreshToken, user, auth.kycStatus);
                }
                mediator.setValue(Resource.success(user));
            } else if (resource.status == Resource.Status.ERROR) {
                mediator.setValue(Resource.error(resource.message, null));
            }
        });

        return mediator;
    }

    @Override
    public LiveData<Resource<Void>> logout() {
        if (tokenManager.isDemoMode()) {
            MutableLiveData<Resource<Void>> liveData = new MutableLiveData<>();
            tokenManager.clearSession();
            executor.execute(walletDatabase::clearAllTables);
            liveData.setValue(Resource.success(null));
            return liveData;
        }

        LiveData<Resource<Void>> source = remoteDataSource.logout();
        MediatorLiveData<Resource<Void>> mediator = new MediatorLiveData<>();
        mediator.setValue(Resource.loading());
        mediator.addSource(source, resource -> {
            if (resource == null || resource.status == Resource.Status.LOADING) {
                return;
            }
            mediator.removeSource(source);
            tokenManager.clearSession();
            executor.execute(walletDatabase::clearAllTables);
            mediator.setValue(Resource.success(null));
        });

        return mediator;
    }

    @Override
    public LiveData<Resource<Void>> deleteAccount(String password, String googleIdToken, String confirmation) {
        if (tokenManager.isDemoMode()) {
            MutableLiveData<Resource<Void>> liveData = new MutableLiveData<>();
            tokenManager.clearSession();
            executor.execute(walletDatabase::clearAllTables);
            liveData.setValue(Resource.success(null));
            return liveData;
        }

        LiveData<Resource<Void>> source = remoteDataSource.deleteAccount(password, googleIdToken, confirmation);
        MediatorLiveData<Resource<Void>> mediator = new MediatorLiveData<>();
        mediator.setValue(Resource.loading());
        mediator.addSource(source, resource -> {
            if (resource == null || resource.status == Resource.Status.LOADING) {
                return;
            }
            mediator.removeSource(source);
            if (resource.status == Resource.Status.SUCCESS) {
                tokenManager.clearSession();
                executor.execute(walletDatabase::clearAllTables);
                mediator.setValue(Resource.success(null));
            } else {
                mediator.setValue(Resource.error(resource.message, null));
            }
        });

        return mediator;
    }

    @Override
    public LiveData<Resource<TwoFactorStatusResponse>> get2faStatus() {
        return remoteDataSource.get2faStatus();
    }

    @Override
    public LiveData<Resource<TwoFactorSetupResponse>> enable2fa() {
        return remoteDataSource.enable2fa();
    }

    @Override
    public LiveData<Resource<Void>> verify2fa(String code) {
        return remoteDataSource.verify2fa(code);
    }

    @Override
    public LiveData<Resource<Void>> disable2fa(String code) {
        return remoteDataSource.disable2fa(code);
    }

    @Override
    public boolean isLoggedIn() {
        return tokenManager.isLoggedIn();
    }

    @Override
    public boolean isDemoMode() {
        return tokenManager.isDemoMode();
    }

    @Override
    public String getCurrentUserId() {
        return tokenManager.getUserId();
    }

    @Override
    public String getCurrentUserEmail() {
        return tokenManager.getUserEmail();
    }

    @Override
    public String getCurrentUserName() {
        return tokenManager.getUserName();
    }
}
