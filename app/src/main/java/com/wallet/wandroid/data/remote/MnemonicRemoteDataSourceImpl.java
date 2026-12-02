package com.wallet.wandroid.data.remote;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.gson.Gson;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.ExportMnemonicRequest;
import com.wallet.wandroid.network.MnemonicResponse;
import javax.inject.Inject;
import javax.inject.Singleton;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class MnemonicRemoteDataSourceImpl implements MnemonicRemoteDataSource {
    private final ApiService apiService;
    private final Gson gson = new Gson();

    @Inject
    public MnemonicRemoteDataSourceImpl(ApiService apiService) {
        this.apiService = apiService;
    }

    @Override
    public LiveData<Resource<Void>> requestOtp() {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.requestMnemonicOtp().enqueue(new Callback<ApiResponse<Void>>() {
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
    public LiveData<Resource<MnemonicResponse>> exportMnemonic(String password, String code) {
        MutableLiveData<Resource<MnemonicResponse>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.exportMnemonic(new ExportMnemonicRequest(password, code))
                .enqueue(new Callback<ApiResponse<MnemonicResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<MnemonicResponse>> call,
                                           Response<ApiResponse<MnemonicResponse>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            ApiResponse<MnemonicResponse> body = response.body();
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
                    public void onFailure(Call<ApiResponse<MnemonicResponse>> call, Throwable t) {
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
