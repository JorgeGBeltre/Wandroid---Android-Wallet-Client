package com.wallet.wandroid.domain.usecase;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Card;
import com.wallet.wandroid.domain.repository.CardRepository;
import javax.inject.Inject;

public class AddCardUseCase {
    private final CardRepository cardRepository;

    @Inject
    public AddCardUseCase(CardRepository cardRepository) {
        this.cardRepository = cardRepository;
    }

    public LiveData<Resource<Card>> execute(String cardholderName, String cardToken, String last4Digits, String expirationMonth,
                                           String expirationYear, String cardType, String cardCategory, String cardSkin) {
        return cardRepository.addCard(cardholderName, cardToken, last4Digits, expirationMonth, expirationYear, cardType, cardCategory, cardSkin);
    }
}
