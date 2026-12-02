package com.wallet.wandroid.domain.repository;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Card;
import java.util.List;

public interface CardRepository {
    LiveData<Resource<List<Card>>> getCards(boolean forceRefresh);
    LiveData<Resource<Card>> addCard(String cardholderName, String cardToken, String last4Digits, String expirationMonth,
                                     String expirationYear, String cardType, String cardCategory, String cardSkin);
    LiveData<Resource<Void>> deleteCard(String cardId);
    LiveData<Resource<Void>> setDefaultCard(String cardId);
}
