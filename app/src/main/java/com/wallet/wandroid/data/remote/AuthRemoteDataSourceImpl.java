package com.wallet.wandroid.data.remote;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.gson.Gson;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.AuthResponse;
import com.wallet.wandroid.network.LoginRequest;
import com.wallet.wandroid.network.RegisterRequest;
import com.wallet.wandroid.network.GoogleLoginRequest;
import com.wallet.wandroid.network.ActivateRequest;
import com.wallet.wandroid.network.ChangePasswordRequest;
import com.wallet.wandroid.network.DeleteAccountRequest;
import com.wallet.wandroid.network.LogoutRequest;
import com.wallet.wandroid.network.TwoFactorCodeRequest;
import com.wallet.wandroid.network.TwoFactorSetupResponse;
import com.wallet.wandroid.network.TwoFactorStatusResponse;
import com.wallet.wandroid.network.VerifyLogin2faRequest;
import com.wallet.wandroid.util.TokenManager;
import javax.inject.Inject;
import javax.inject.Singleton;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class AuthRemoteDataSourceImpl implements AuthRemoteDataSource {
    private final ApiService apiService;
    private final TokenManager tokenManager;
    private final Gson gson = new Gson();

    @Inject
    public AuthRemoteDataSourceImpl(ApiService apiService, TokenManager tokenManager) {
        this.apiService = apiService;
        this.tokenManager = tokenManager;
    }

    @Override
    public LiveData<Resource<AuthResponse>> login(String email, String password) {
        MutableLiveData<Resource<AuthResponse>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.login(new LoginRequest(email, password)).enqueue(new Callback<ApiResponse<AuthResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthResponse>> call, Response<ApiResponse<AuthResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<AuthResponse> body = response.body();
                    if (body.success) {
                        result.setValue(Resource.success(body.data));
                    } else {
                        result.setValue(Resource.error(body.message, null));
                    }
                } else {
                    result.setValue(Resource.error(parseError(response), null));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthResponse>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<AuthResponse>> verifyLogin2fa(String email, String password, String code) {
        MutableLiveData<Resource<AuthResponse>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.verifyLogin2fa(new VerifyLogin2faRequest(email, password, code)).enqueue(new Callback<ApiResponse<AuthResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthResponse>> call, Response<ApiResponse<AuthResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<AuthResponse> body = response.body();
                    if (body.success) {
                        result.setValue(Resource.success(body.data));
                    } else {
                        result.setValue(Resource.error(body.message, null));
                    }
                } else {
                    result.setValue(Resource.error(parseError(response), null));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthResponse>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<AuthResponse>> googleLogin(String firebaseIdToken) {
        MutableLiveData<Resource<AuthResponse>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.googleLogin(new GoogleLoginRequest(firebaseIdToken)).enqueue(new Callback<ApiResponse<AuthResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthResponse>> call, Response<ApiResponse<AuthResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<AuthResponse> body = response.body();
                    if (body.success) {
                        result.setValue(Resource.success(body.data));
                    } else {
                        result.setValue(Resource.error(body.message, null));
                    }
                } else {
                    result.setValue(Resource.error(parseError(response), null));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthResponse>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<AuthResponse>> activate(String email, String code) {
        MutableLiveData<Resource<AuthResponse>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.activate(new ActivateRequest(email, code)).enqueue(new Callback<ApiResponse<AuthResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthResponse>> call, Response<ApiResponse<AuthResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<AuthResponse> body = response.body();
                    if (body.success) {
                        result.setValue(Resource.success(body.data));
                    } else {
                        result.setValue(Resource.error(body.message, null));
                    }
                } else {
                    result.setValue(Resource.error(parseError(response), null));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthResponse>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<AuthResponse>> register(String email, String password, String fullName) {
        MutableLiveData<Resource<AuthResponse>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.register(new RegisterRequest(email, password, fullName)).enqueue(new Callback<ApiResponse<AuthResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthResponse>> call, Response<ApiResponse<AuthResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<AuthResponse> body = response.body();
                    if (body.success) {
                        result.setValue(Resource.success(body.data));
                    } else {
                        result.setValue(Resource.error(body.message, null));
                    }
                } else {
                    result.setValue(Resource.error(parseError(response), null));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthResponse>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<Void>> logout() {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        String refreshToken = tokenManager.getRefreshToken();
        apiService.logout(new LogoutRequest(refreshToken != null ? refreshToken : "")).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                if (response.isSuccessful()) {
                    result.setValue(Resource.success(null));
                } else {
                    result.setValue(Resource.error(parseError(response), null));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<TwoFactorStatusResponse>> get2faStatus() {
        MutableLiveData<Resource<TwoFactorStatusResponse>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.get2faStatus().enqueue(new Callback<ApiResponse<TwoFactorStatusResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<TwoFactorStatusResponse>> call, Response<ApiResponse<TwoFactorStatusResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<TwoFactorStatusResponse> body = response.body();
                    if (body.success) {
                        result.setValue(Resource.success(body.data));
                    } else {
                        result.setValue(Resource.error(body.message, null));
                    }
                } else {
                    result.setValue(Resource.error(parseError(response), null));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<TwoFactorStatusResponse>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<TwoFactorSetupResponse>> enable2fa() {
        MutableLiveData<Resource<TwoFactorSetupResponse>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.enable2fa().enqueue(new Callback<ApiResponse<TwoFactorSetupResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<TwoFactorSetupResponse>> call, Response<ApiResponse<TwoFactorSetupResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<TwoFactorSetupResponse> body = response.body();
                    if (body.success) {
                        result.setValue(Resource.success(body.data));
                    } else {
                        result.setValue(Resource.error(body.message, null));
                    }
                } else {
                    result.setValue(Resource.error(parseError(response), null));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<TwoFactorSetupResponse>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<Void>> verify2fa(String code) {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.verify2fa(new TwoFactorCodeRequest(code)).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Void> body = response.body();
                    if (body.success) {
                        result.setValue(Resource.success(null));
                    } else {
                        result.setValue(Resource.error(body.message, null));
                    }
                } else {
                    result.setValue(Resource.error(parseError(response), null));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<Void>> disable2fa(String code) {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.disable2fa(new TwoFactorCodeRequest(code)).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Void> body = response.body();
                    if (body.success) {
                        result.setValue(Resource.success(null));
                    } else {
                        result.setValue(Resource.error(body.message, null));
                    }
                } else {
                    result.setValue(Resource.error(parseError(response), null));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<Void>> changePassword(String currentPassword, String newPassword) {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.changePassword(new ChangePasswordRequest(currentPassword, newPassword)).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                if (response.isSuccessful()) {
                    result.setValue(Resource.success(null));
                } else {
                    result.setValue(Resource.error(parseError(response), null));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<Void>> deleteAccount(String password, String googleIdToken, String confirmation) {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.deleteAccount(new DeleteAccountRequest(password, googleIdToken, confirmation))
                .enqueue(new Callback<ApiResponse<Void>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().success) {
                            result.setValue(Resource.success(null));
                        } else if (response.isSuccessful()) {
                            result.setValue(Resource.error(
                                    response.body() != null ? response.body().message : "No se pudo eliminar la cuenta", null));
                        } else {
                            result.setValue(Resource.error(parseError(response), null));
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                        result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
                    }
                });

        return result;
    }

    private String parseError(Response<?> response) {
        try {
            if (response.errorBody() != null) {
                String errorJson = response.errorBody().string();
                ApiResponse<?> apiResponse = gson.fromJson(errorJson, ApiResponse.class);
                if (apiResponse != null && apiResponse.message != null) {
                    return apiResponse.message;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "Ocurrió un error en el servidor (" + response.code() + ")";
    }
}
