package com.wallet.wandroid.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.data.local.CardDao;
import com.wallet.wandroid.data.local.CardEntity;
import com.wallet.wandroid.domain.model.Card;
import com.wallet.wandroid.domain.repository.CardRepository;
import com.wallet.wandroid.network.AddCardRequest;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.CardResponse;
import com.wallet.wandroid.util.DemoData;
import com.wallet.wandroid.util.TokenManager;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import javax.inject.Inject;
import javax.inject.Singleton;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class CardRepositoryImpl implements CardRepository {
    private final ApiService api;
    private final CardDao cardDao;
    private final TokenManager tokenManager;
    private final Executor executor;

    @Inject
    public CardRepositoryImpl(ApiService api, CardDao cardDao, TokenManager tokenManager, Executor executor) {
        this.api = api;
        this.cardDao = cardDao;
        this.tokenManager = tokenManager;
        this.executor = executor;
    }

    @Override
    public LiveData<Resource<List<Card>>> getCards(boolean forceRefresh) {
        MediatorLiveData<Resource<List<Card>>> result = new MediatorLiveData<>();
        result.setValue(Resource.loading());

        LiveData<List<CardEntity>> dbSource = cardDao.getCards();
        result.addSource(dbSource, entities -> {
            List<Card> domainList = mapEntities(entities);
            if (domainList.isEmpty() && tokenManager.isDemoMode()) {
                executor.execute(() -> {
                    List<CardEntity> demoEntities = new ArrayList<>();
                    for (CardResponse r : DemoData.cards()) {
                        demoEntities.add(new CardEntity(r.id, r.cardholderName, r.last4Digits, r.maskedNumber,
                                r.expirationMonth, r.expirationYear, r.cardType, r.cardCategory, r.isDefault));
                    }
                    cardDao.insertAll(demoEntities);
                });
            } else {
                result.setValue(Resource.success(domainList));
            }
        });

        if (!tokenManager.isDemoMode() && (forceRefresh || dbSource.getValue() == null || dbSource.getValue().isEmpty())) {
            api.getCards(tokenManager.getBearerToken()).enqueue(new Callback<List<CardResponse>>() {
                @Override
                public void onResponse(Call<List<CardResponse>> call, Response<List<CardResponse>> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        executor.execute(() -> {
                            List<CardEntity> entities = new ArrayList<>();
                            for (CardResponse r : response.body()) {
                                entities.add(new CardEntity(r.id, r.cardholderName, r.last4Digits, r.maskedNumber,
                                        r.expirationMonth, r.expirationYear, r.cardType, r.cardCategory, r.isDefault));
                            }
                            cardDao.deleteAll();
                            cardDao.insertAll(entities);
                        });
                    } else {
                        List<CardEntity> currentVal = dbSource.getValue();
                        if (currentVal == null || currentVal.isEmpty()) {
                            result.postValue(Resource.error("Error al obtener tarjetas del servidor", null));
                        }
                    }
                }

                @Override
                public void onFailure(Call<List<CardResponse>> call, Throwable t) {
                    List<CardEntity> currentVal = dbSource.getValue();
                    if (currentVal == null || currentVal.isEmpty()) {
                        result.postValue(Resource.error("Sin conexión. No se pudieron cargar las tarjetas.", t));
                    }
                }
            });
        }

        return result;
    }

    @Override
    public LiveData<Resource<Card>> addCard(String cardholderName, String cardNumber, String expirationMonth,
                                           String expirationYear, String cardType, String cardCategory) {
        MutableLiveData<Resource<Card>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.loading());

        AddCardRequest request = new AddCardRequest();
        request.cardholderName = cardholderName;
        request.cardNumber = cardNumber;
        request.expirationMonth = expirationMonth;
        request.expirationYear = expirationYear;
        request.cardType = cardType;
        request.cardCategory = cardCategory;

        if (tokenManager.isDemoMode()) {
            executor.execute(() -> {
                CardResponse r = DemoData.addCard(request);
                CardEntity entity = new CardEntity(r.id, r.cardholderName, r.last4Digits, r.maskedNumber,
                        r.expirationMonth, r.expirationYear, r.cardType, r.cardCategory, r.isDefault);
                cardDao.insert(entity);
                liveData.postValue(Resource.success(new Card(r.id, r.cardholderName, r.last4Digits, r.maskedNumber,
                        r.expirationMonth, r.expirationYear, r.cardType, r.cardCategory, r.isDefault)));
            });
            return liveData;
        }

        api.addCard(tokenManager.getBearerToken(), request).enqueue(new Callback<CardResponse>() {
            @Override
            public void onResponse(Call<CardResponse> call, Response<CardResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    CardResponse r = response.body();
                    executor.execute(() -> {
                        CardEntity entity = new CardEntity(r.id, r.cardholderName, r.last4Digits, r.maskedNumber,
                                r.expirationMonth, r.expirationYear, r.cardType, r.cardCategory, r.isDefault);
                        cardDao.insert(entity);
                        liveData.postValue(Resource.success(new Card(r.id, r.cardholderName, r.last4Digits, r.maskedNumber,
                                r.expirationMonth, r.expirationYear, r.cardType, r.cardCategory, r.isDefault)));
                    });
                } else {
                    liveData.setValue(Resource.error("Error al registrar la tarjeta en el servidor.", null));
                }
            }

            @Override
            public void onFailure(Call<CardResponse> call, Throwable t) {
                liveData.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return liveData;
    }

    @Override
    public LiveData<Resource<Void>> deleteCard(String cardId) {
        MutableLiveData<Resource<Void>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.loading());

        if (tokenManager.isDemoMode()) {
            executor.execute(() -> {
                DemoData.deleteCard(cardId);
                cardDao.deleteById(cardId);
                liveData.postValue(Resource.success(null));
            });
            return liveData;
        }

        api.deleteCard(tokenManager.getBearerToken(), cardId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    executor.execute(() -> {
                        cardDao.deleteById(cardId);
                        liveData.postValue(Resource.success(null));
                    });
                } else {
                    liveData.setValue(Resource.error("Error al eliminar la tarjeta en el servidor.", null));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                liveData.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return liveData;
    }

    @Override
    public LiveData<Resource<Void>> setDefaultCard(String cardId) {
        MutableLiveData<Resource<Void>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.loading());

        if (tokenManager.isDemoMode()) {
            executor.execute(() -> {
                DemoData.setDefaultCard(cardId);
                cardDao.setDefault(cardId);
                liveData.postValue(Resource.success(null));
            });
            return liveData;
        }

        api.setDefaultCard(tokenManager.getBearerToken(), cardId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    executor.execute(() -> {
                        cardDao.setDefault(cardId);
                        liveData.postValue(Resource.success(null));
                    });
                } else {
                    liveData.setValue(Resource.error("Error al actualizar tarjeta predeterminada en el servidor.", null));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                liveData.setValue(Resource.error("Error de red: " + t.getMessage(), t));
            }
        });

        return liveData;
    }

    private List<Card> mapEntities(List<CardEntity> entities) {
        List<Card> list = new ArrayList<>();
        if (entities != null) {
            for (CardEntity e : entities) {
                list.add(new Card(e.id, e.cardholderName, e.last4Digits, e.maskedNumber,
                        e.expirationMonth, e.expirationYear, e.cardType, e.cardCategory, e.isDefault));
            }
        }
        return list;
    }
}
