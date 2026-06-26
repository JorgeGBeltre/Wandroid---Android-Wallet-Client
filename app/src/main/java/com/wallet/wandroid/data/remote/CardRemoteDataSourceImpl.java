package com.wallet.wandroid.data.remote;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.gson.Gson;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.AddCardRequest;
import com.wallet.wandroid.network.CardResponse;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class CardRemoteDataSourceImpl implements CardRemoteDataSource {
    private final ApiService apiService;
    private final Gson gson = new Gson();

    @Inject
    public CardRemoteDataSourceImpl(ApiService apiService) {
        this.apiService = apiService;
    }

    @Override
    public LiveData<Resource<CardResponse>> addCard(AddCardRequest request) {
        MutableLiveData<Resource<CardResponse>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.addCard(request).enqueue(new Callback<ApiResponse<CardResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<CardResponse>> call, Response<ApiResponse<CardResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<CardResponse> body = response.body();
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
            public void onFailure(Call<ApiResponse<CardResponse>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<List<CardResponse>>> getCards() {
        MutableLiveData<Resource<List<CardResponse>>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.getCards().enqueue(new Callback<ApiResponse<List<CardResponse>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<CardResponse>>> call, Response<ApiResponse<List<CardResponse>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<List<CardResponse>> body = response.body();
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
            public void onFailure(Call<ApiResponse<List<CardResponse>>> call, Throwable t) {
                result.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<Void>> deleteCard(String cardId) {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.deleteCard(cardId).enqueue(new Callback<ApiResponse<Void>>() {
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
    public LiveData<Resource<Void>> setDefaultCard(String cardId) {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>();
        result.setValue(Resource.loading());

        apiService.setDefaultCard(cardId).enqueue(new Callback<ApiResponse<Void>>() {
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
