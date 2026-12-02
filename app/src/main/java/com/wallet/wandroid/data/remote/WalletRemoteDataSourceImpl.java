package com.wallet.wandroid.data.remote;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.gson.Gson;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.PriceDto;
import com.wallet.wandroid.network.WalletBalanceResponse;
import com.wallet.wandroid.network.WalletDto;
import com.wallet.wandroid.network.YieldDto;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class WalletRemoteDataSourceImpl implements WalletRemoteDataSource {
    private final ApiService apiService;
    private final Gson gson = new Gson();

    @Inject
    public WalletRemoteDataSourceImpl(ApiService apiService) {
        this.apiService = apiService;
    }

    @Override
    public LiveData<Resource<List<WalletDto>>> getWallets() {
        MutableLiveData<Resource<List<WalletDto>>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.getWallets().enqueue(new Callback<ApiResponse<List<WalletDto>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<WalletDto>>> call, Response<ApiResponse<List<WalletDto>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<List<WalletDto>> body = response.body();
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
            public void onFailure(Call<ApiResponse<List<WalletDto>>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<WalletBalanceResponse>> getBalance() {
        MutableLiveData<Resource<WalletBalanceResponse>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.getBalance().enqueue(new Callback<ApiResponse<WalletBalanceResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<WalletBalanceResponse>> call, Response<ApiResponse<WalletBalanceResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<WalletBalanceResponse> body = response.body();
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
            public void onFailure(Call<ApiResponse<WalletBalanceResponse>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<List<PriceDto>>> getPrices() {
        MutableLiveData<Resource<List<PriceDto>>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.getPrices().enqueue(new Callback<ApiResponse<List<PriceDto>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<PriceDto>>> call, Response<ApiResponse<List<PriceDto>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<List<PriceDto>> body = response.body();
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
            public void onFailure(Call<ApiResponse<List<PriceDto>>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<List<YieldDto>>> getYields() {
        MutableLiveData<Resource<List<YieldDto>>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.getYields().enqueue(new Callback<ApiResponse<List<YieldDto>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<YieldDto>>> call, Response<ApiResponse<List<YieldDto>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<List<YieldDto>> body = response.body();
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
            public void onFailure(Call<ApiResponse<List<YieldDto>>> call, Throwable t) {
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
