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
import com.wallet.wandroid.network.CardResponse;
import com.wallet.wandroid.util.DemoData;
import com.wallet.wandroid.util.TokenManager;
import com.wallet.wandroid.data.remote.CardRemoteDataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class CardRepositoryImpl implements CardRepository {
    private final CardRemoteDataSource remoteDataSource;
    private final CardDao cardDao;
    private final TokenManager tokenManager;
    private final Executor executor;

    @Inject
    public CardRepositoryImpl(CardRemoteDataSource remoteDataSource, CardDao cardDao, TokenManager tokenManager, Executor executor) {
        this.remoteDataSource = remoteDataSource;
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
                                r.expirationMonth, r.expirationYear, r.cardType, r.cardCategory, r.isDefault, r.cardSkin));
                    }
                    cardDao.insertAll(demoEntities);
                });
            } else {
                result.setValue(Resource.success(domainList));
            }
        });

        if (!tokenManager.isDemoMode() && (forceRefresh || dbSource.getValue() == null || dbSource.getValue().isEmpty())) {
            LiveData<Resource<List<CardResponse>>> remoteSource = remoteDataSource.getCards();
            result.addSource(remoteSource, resource -> {
                if (resource.status == Resource.Status.SUCCESS && resource.data != null) {
                    executor.execute(() -> {
                        List<CardEntity> entities = new ArrayList<>();
                        for (CardResponse r : resource.data) {
                            entities.add(new CardEntity(r.id, r.cardholderName, r.last4Digits, r.maskedNumber,
                                    r.expirationMonth, r.expirationYear, r.cardType, r.cardCategory, r.isDefault, r.cardSkin));
                        }
                        cardDao.deleteAll();
                        cardDao.insertAll(entities);
                    });
                } else if (resource.status == Resource.Status.ERROR) {
                    List<CardEntity> currentVal = dbSource.getValue();
                    if (currentVal == null || currentVal.isEmpty()) {
                        result.setValue(Resource.error(resource.message, null));
                    }
                }
            });
        }

        return result;
    }

    @Override
    public LiveData<Resource<Card>> addCard(String cardholderName, String cardToken, String last4Digits, String expirationMonth,
                                           String expirationYear, String cardType, String cardCategory, String cardSkin) {
        AddCardRequest request = new AddCardRequest();
        request.cardholderName = cardholderName;
        request.cardToken = cardToken;
        request.last4Digits = last4Digits;
        request.expirationMonth = expirationMonth;
        request.expirationYear = expirationYear;
        request.cardType = cardType;
        request.cardCategory = cardCategory;
        request.cardSkin = cardSkin;

        if (tokenManager.isDemoMode()) {
            MutableLiveData<Resource<Card>> liveData = new MutableLiveData<>();
            liveData.setValue(Resource.loading());
            executor.execute(() -> {
                CardResponse r = DemoData.addCard(request);
                CardEntity entity = new CardEntity(r.id, r.cardholderName, r.last4Digits, r.maskedNumber,
                        r.expirationMonth, r.expirationYear, r.cardType, r.cardCategory, r.isDefault, r.cardSkin);
                cardDao.insert(entity);
                liveData.postValue(Resource.success(new Card(r.id, r.cardholderName, r.last4Digits, r.maskedNumber,
                        r.expirationMonth, r.expirationYear, r.cardType, r.cardCategory, r.isDefault, r.cardSkin)));
            });
            return liveData;
        }

        LiveData<Resource<CardResponse>> source = remoteDataSource.addCard(request);
        MediatorLiveData<Resource<Card>> mediator = new MediatorLiveData<>();
        mediator.setValue(Resource.loading());
        mediator.addSource(source, resource -> {
            if (resource.status == Resource.Status.SUCCESS && resource.data != null) {
                CardResponse r = resource.data;
                executor.execute(() -> {
                    CardEntity entity = new CardEntity(r.id, r.cardholderName, r.last4Digits, r.maskedNumber,
                            r.expirationMonth, r.expirationYear, r.cardType, r.cardCategory, r.isDefault, r.cardSkin);
                    cardDao.insert(entity);
                    mediator.postValue(Resource.success(new Card(r.id, r.cardholderName, r.last4Digits, r.maskedNumber,
                            r.expirationMonth, r.expirationYear, r.cardType, r.cardCategory, r.isDefault, r.cardSkin)));
                });
            } else if (resource.status == Resource.Status.ERROR) {
                mediator.setValue(Resource.error(resource.message, null));
            }
        });

        return mediator;
    }

    @Override
    public LiveData<Resource<Void>> deleteCard(String cardId) {
        if (tokenManager.isDemoMode()) {
            MutableLiveData<Resource<Void>> liveData = new MutableLiveData<>();
            liveData.setValue(Resource.loading());
            executor.execute(() -> {
                DemoData.deleteCard(cardId);
                cardDao.deleteById(cardId);
                liveData.postValue(Resource.success(null));
            });
            return liveData;
        }

        LiveData<Resource<Void>> source = remoteDataSource.deleteCard(cardId);
        MediatorLiveData<Resource<Void>> mediator = new MediatorLiveData<>();
        mediator.setValue(Resource.loading());
        mediator.addSource(source, resource -> {
            if (resource.status == Resource.Status.SUCCESS) {
                executor.execute(() -> {
                    cardDao.deleteById(cardId);
                    mediator.postValue(Resource.success(null));
                });
            } else if (resource.status == Resource.Status.ERROR) {
                mediator.setValue(Resource.error(resource.message, null));
            }
        });

        return mediator;
    }

    @Override
    public LiveData<Resource<Void>> setDefaultCard(String cardId) {
        if (tokenManager.isDemoMode()) {
            MutableLiveData<Resource<Void>> liveData = new MutableLiveData<>();
            liveData.setValue(Resource.loading());
            executor.execute(() -> {
                DemoData.setDefaultCard(cardId);
                cardDao.setDefault(cardId);
                liveData.postValue(Resource.success(null));
            });
            return liveData;
        }

        LiveData<Resource<Void>> source = remoteDataSource.setDefaultCard(cardId);
        MediatorLiveData<Resource<Void>> mediator = new MediatorLiveData<>();
        mediator.setValue(Resource.loading());
        mediator.addSource(source, resource -> {
            if (resource.status == Resource.Status.SUCCESS) {
                executor.execute(() -> {
                    cardDao.setDefault(cardId);
                    mediator.postValue(Resource.success(null));
                });
            } else if (resource.status == Resource.Status.ERROR) {
                mediator.setValue(Resource.error(resource.message, null));
            }
        });

        return mediator;
    }

    private List<Card> mapEntities(List<CardEntity> entities) {
        List<Card> list = new ArrayList<>();
        if (entities != null) {
            for (CardEntity e : entities) {
                list.add(new Card(e.id, e.cardholderName, e.last4Digits, e.maskedNumber,
                        e.expirationMonth, e.expirationYear, e.cardType, e.cardCategory, e.isDefault, e.cardSkin));
            }
        }
        return list;
    }
}
