package com.wallet.wandroid.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Card;
import com.wallet.wandroid.domain.usecase.AddCardUseCase;
import com.wallet.wandroid.domain.usecase.DeleteCardUseCase;
import com.wallet.wandroid.domain.usecase.GetCardsUseCase;
import com.wallet.wandroid.domain.usecase.SetDefaultCardUseCase;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.List;
import javax.inject.Inject;

@HiltViewModel
public class CardsViewModel extends ViewModel {
    private final GetCardsUseCase getCardsUseCase;
    private final AddCardUseCase addCardUseCase;
    private final DeleteCardUseCase deleteCardUseCase;
    private final SetDefaultCardUseCase setDefaultCardUseCase;

    private final MediatorLiveData<Resource<List<Card>>> cardsState = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<Card>> addCardState = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<Void>> deleteCardState = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<Void>> setDefaultCardState = new MediatorLiveData<>();

    @Inject
    public CardsViewModel(GetCardsUseCase getCardsUseCase, AddCardUseCase addCardUseCase,
                          DeleteCardUseCase deleteCardUseCase, SetDefaultCardUseCase setDefaultCardUseCase) {
        this.getCardsUseCase = getCardsUseCase;
        this.addCardUseCase = addCardUseCase;
        this.deleteCardUseCase = deleteCardUseCase;
        this.setDefaultCardUseCase = setDefaultCardUseCase;
    }

    public LiveData<Resource<List<Card>>> getCardsState() { return cardsState; }
    public LiveData<Resource<Card>> getAddCardState() { return addCardState; }
    public LiveData<Resource<Void>> getDeleteCardState() { return deleteCardState; }
    public LiveData<Resource<Void>> getSetDefaultCardState() { return setDefaultCardState; }

    public void loadCards(boolean forceRefresh) {
        cardsState.setValue(Resource.loading());
        LiveData<Resource<List<Card>>> source = getCardsUseCase.execute(forceRefresh);
        cardsState.addSource(source, resource -> {
            cardsState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                cardsState.removeSource(source);
            }
        });
    }

    public void addCard(String cardholderName, String cardToken, String last4Digits, String expirationMonth,
                        String expirationYear, String cardType, String cardCategory, String cardSkin) {
        addCardState.setValue(Resource.loading());
        LiveData<Resource<Card>> source = addCardUseCase.execute(cardholderName, cardToken, last4Digits, expirationMonth, expirationYear, cardType, cardCategory, cardSkin);
        addCardState.addSource(source, resource -> {
            addCardState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                addCardState.removeSource(source);
            }
        });
    }

    public void deleteCard(String cardId) {
        deleteCardState.setValue(Resource.loading());
        LiveData<Resource<Void>> source = deleteCardUseCase.execute(cardId);
        deleteCardState.addSource(source, resource -> {
            deleteCardState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                deleteCardState.removeSource(source);
            }
        });
    }

    public void setDefaultCard(String cardId) {
        setDefaultCardState.setValue(Resource.loading());
        LiveData<Resource<Void>> source = setDefaultCardUseCase.execute(cardId);
        setDefaultCardState.addSource(source, resource -> {
            setDefaultCardState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                setDefaultCardState.removeSource(source);
            }
        });
    }
}
