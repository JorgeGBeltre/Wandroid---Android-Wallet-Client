package com.wallet.wandroid.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.User;
import com.wallet.wandroid.domain.repository.AuthRepository;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.AuthResponse;
import com.wallet.wandroid.network.GoogleLoginRequest;
import com.wallet.wandroid.network.LoginRequest;
import com.wallet.wandroid.network.RegisterRequest;
import com.wallet.wandroid.network.UserDto;
import com.wallet.wandroid.util.DemoData;
import com.wallet.wandroid.util.TokenManager;
import java.io.IOException;
import java.util.concurrent.Executor;
import javax.inject.Inject;
import javax.inject.Singleton;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class AuthRepositoryImpl implements AuthRepository {
    private final ApiService api;
    private final TokenManager tokenManager;
    private final Executor executor;

    @Inject
    public AuthRepositoryImpl(ApiService api, TokenManager tokenManager, Executor executor) {
        this.api = api;
        this.tokenManager = tokenManager;
        this.executor = executor;
    }

    @Override
    public LiveData<Resource<User>> login(String email, String password) {
        MutableLiveData<Resource<User>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.loading());

        if ("demo@wallet.com".equalsIgnoreCase(email) && "1234".equals(password)) {
            User demoUser = new User("demo-user-id", "demo@wallet.com", "Demo User", "VERIFIED");
            tokenManager.saveSession(
                    DemoData.DEMO_TOKEN,
                    "demo-refresh-token",
                    demoUser.getId(),
                    demoUser.getEmail(),
                    demoUser.getFullName()
            );
            liveData.setValue(Resource.success(demoUser));
            return liveData;
        }

        api.login(new LoginRequest(email, password)).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse auth = response.body();
                    User user = mapUser(auth.user);
                    tokenManager.saveSession(auth.token, auth.refreshToken, user.getId(), user.getEmail(), user.getFullName());
                    liveData.setValue(Resource.success(user));
                } else {
                    liveData.setValue(Resource.error("Error al iniciar sesión. Revisa tus credenciales.", null));
                }
            }

            @Override
            public void onFailure(Call<AuthResponse> call, Throwable t) {
                liveData.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return liveData;
    }

    @Override
    public LiveData<Resource<User>> googleLogin(String firebaseIdToken) {
        MutableLiveData<Resource<User>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.loading());

        api.googleLogin(new GoogleLoginRequest(firebaseIdToken)).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse auth = response.body();
                    User user = mapUser(auth.user);
                    tokenManager.saveSession(auth.token, auth.refreshToken, user.getId(), user.getEmail(), user.getFullName());
                    liveData.setValue(Resource.success(user));
                } else {
                    liveData.setValue(Resource.error("Error de autenticación con el servidor.", null));
                }
            }

            @Override
            public void onFailure(Call<AuthResponse> call, Throwable t) {
                liveData.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return liveData;
    }

    @Override
    public LiveData<Resource<User>> register(String email, String password, String fullName) {
        MutableLiveData<Resource<User>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.loading());

        api.register(new RegisterRequest(email, password, fullName)).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse auth = response.body();
                    User user = mapUser(auth.user);
                    tokenManager.saveSession(auth.token, auth.refreshToken, user.getId(), user.getEmail(), user.getFullName());
                    liveData.setValue(Resource.success(user));
                } else {
                    liveData.setValue(Resource.error("Error al registrar el usuario.", null));
                }
            }

            @Override
            public void onFailure(Call<AuthResponse> call, Throwable t) {
                liveData.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return liveData;
    }

    @Override
    public LiveData<Resource<Void>> logout() {
        MutableLiveData<Resource<Void>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.loading());

        if (tokenManager.isDemoMode()) {
            tokenManager.clearSession();
            liveData.setValue(Resource.success(null));
            return liveData;
        }

        String bearer = tokenManager.getBearerToken();
        api.logout(bearer).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                tokenManager.clearSession();
                liveData.setValue(Resource.success(null));
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                tokenManager.clearSession();
                liveData.setValue(Resource.success(null));
            }
        });

        return liveData;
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

    private User mapUser(UserDto dto) {
        if (dto == null) {
            return new User("", "", "", "");
        }
        return new User(dto.id, dto.email, dto.fullName, dto.kycStatus);
    }
}
