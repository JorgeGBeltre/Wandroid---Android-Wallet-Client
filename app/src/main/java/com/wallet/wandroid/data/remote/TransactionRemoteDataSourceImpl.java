package com.wallet.wandroid.data.remote;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.gson.Gson;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.TransactionDto;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class TransactionRemoteDataSourceImpl implements TransactionRemoteDataSource {
    private final ApiService apiService;
    private final Gson gson = new Gson();

    @Inject
    public TransactionRemoteDataSourceImpl(ApiService apiService) {
        this.apiService = apiService;
    }

    @Override
    public LiveData<Resource<List<TransactionDto>>> getTransactions() {
        MutableLiveData<Resource<List<TransactionDto>>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.getTransactions().enqueue(new Callback<ApiResponse<List<TransactionDto>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<TransactionDto>>> call, Response<ApiResponse<List<TransactionDto>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<List<TransactionDto>> body = response.body();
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
            public void onFailure(Call<ApiResponse<List<TransactionDto>>> call, Throwable t) {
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
