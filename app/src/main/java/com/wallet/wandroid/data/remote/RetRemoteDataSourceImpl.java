package com.wallet.wandroid.data.remote;

import android.util.Log;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.gson.Gson;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.RegisterRetRequest;
import com.wallet.wandroid.network.ResolveRetRequest;
import com.wallet.wandroid.network.ResolveRetResponse;
import com.wallet.wandroid.network.SendCryptoRequest;
import com.wallet.wandroid.network.SendCryptoResponse;
import javax.inject.Inject;
import javax.inject.Singleton;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class RetRemoteDataSourceImpl implements RetRemoteDataSource {
    private static final String TAG = "RetRemoteDataSource";

    private final ApiService apiService;
    private final Gson gson = new Gson();

    @Inject
    public RetRemoteDataSourceImpl(ApiService apiService) {
        this.apiService = apiService;
    }

    @Override
    public void registerRet(String ret) {
        apiService.registerRet(new RegisterRetRequest(ret)).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                if (!response.isSuccessful()) {
                    Log.w(TAG, "registerRet failed: HTTP " + response.code());
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                Log.w(TAG, "registerRet network error: " + t.getMessage());
            }
        });
    }

    @Override
    public LiveData<Resource<ResolveRetResponse>> resolveRet(String ret, String blockchainNetwork) {
        MutableLiveData<Resource<ResolveRetResponse>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.resolveRet(new ResolveRetRequest(ret, blockchainNetwork))
                .enqueue(new Callback<ApiResponse<ResolveRetResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<ResolveRetResponse>> call,
                                           Response<ApiResponse<ResolveRetResponse>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            ApiResponse<ResolveRetResponse> body = response.body();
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
                    public void onFailure(Call<ApiResponse<ResolveRetResponse>> call, Throwable t) {
                        result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
                    }
                });

        return result;
    }

    @Override
    public LiveData<Resource<Void>> requestSendOtp() {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.requestSendOtp().enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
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
    public LiveData<Resource<SendCryptoResponse>> sendCrypto(SendCryptoRequest request) {
        return sendCrypto(java.util.UUID.randomUUID().toString(), request);
    }

    @Override
    public LiveData<Resource<SendCryptoResponse>> sendCrypto(String idempotencyKey, SendCryptoRequest request) {
        MutableLiveData<Resource<SendCryptoResponse>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        Call<ApiResponse<SendCryptoResponse>> call = (idempotencyKey != null && !idempotencyKey.trim().isEmpty())
                ? apiService.sendCrypto(idempotencyKey.trim(), request)
                : apiService.sendCrypto(request);

        call.enqueue(new Callback<ApiResponse<SendCryptoResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<SendCryptoResponse>> call,
                                   Response<ApiResponse<SendCryptoResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<SendCryptoResponse> body = response.body();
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
            public void onFailure(Call<ApiResponse<SendCryptoResponse>> call, Throwable t) {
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
